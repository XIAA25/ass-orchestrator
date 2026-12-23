package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** What players see of each other's items (gacha spec, G-D9). */
class CollectionIntegrationTest extends AbstractIntegrationTest {

    private static final Instant EARLY = Instant.parse("2026-12-23T20:00:00Z");
    private static final Instant LATE = EARLY.plusSeconds(60);

    private Player alice;
    private Player bob;
    private long kirby;
    private long yoshi;

    private record Player(long id, Cookie cookie) {}

    @BeforeEach
    void createPlayersAndItems() throws Exception {
        alice = player("alice");
        bob = player("bob");
        kirby = item("Kirby", 0);
        yoshi = item("Yoshi", 0);
    }

    @Test
    void itRanksByItemsThenByWhoGotThereFirst() throws Exception {
        Player carol = player("carol");
        player("nothing-yet");
        owns(alice, kirby, LATE);
        owns(bob, kirby, EARLY);
        owns(carol, kirby, EARLY);
        owns(carol, yoshi, LATE);

        leaderboard(alice)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", contains("carol", "bob", "alice")))
                .andExpect(jsonPath("$[*].score", contains(2, 1, 1)))
                .andExpect(jsonPath("$[*].rank", contains(1, 2, 3)));

        // Without Yoshi, carol has one item since the same moment as bob.
        mockMvc.perform(delete("/api/admin/gacha/items/" + yoshi).cookie(adminAccessCookie()))
                .andExpect(status().isNoContent());
        leaderboard(alice)
                .andExpect(jsonPath("$[*].username", contains("bob", "carol", "alice")))
                .andExpect(jsonPath("$[*].rank", contains(1, 1, 3)));
    }

    @Test
    void anItemTheViewerLacksIsOnlyCounted() throws Exception {
        long hidden = item("Hush", 2);
        owns(alice, kirby, EARLY);
        owns(bob, kirby, LATE);
        owns(bob, hidden, LATE);

        String body = collection(alice, bob)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"))
                .andExpect(jsonPath("$.items[*].name", contains("Kirby")))
                .andExpect(jsonPath("$.items[0].unlockedAt").value(LATE.toString()))
                .andExpect(jsonPath("$.rarities[0].owned").value(1))
                .andExpect(jsonPath("$.rarities[0].items").value(2))
                .andExpect(jsonPath("$.rarities[2].owned").value(1))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(body).doesNotContain("Hush").doesNotContain("/items/" + hidden + "/");
        mockMvc.perform(get((String) JsonPath.read(body, "$.items[0].imageUrl")).cookie(alice.cookie()))
                .andExpect(status().isOk());

        collection(bob, bob).andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void whoIsBannedOrDoesNotTakePartIsNotShown() throws Exception {
        owns(alice, kirby, EARLY);
        owns(bob, kirby, EARLY);
        jdbcTemplate.update("UPDATE app_user SET banned_at = now() WHERE id = ?", bob.id());
        leaderboard(alice).andExpect(jsonPath("$[*].username", contains("alice")));
        collection(alice, bob).andExpect(status().isNotFound());
        jdbcTemplate.update("UPDATE app_user SET banned_at = NULL WHERE id = ?", bob.id());

        mockMvc.perform(put("/api/users/me/meta-game")
                        .cookie(bob.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":false}"))
                .andExpect(status().isNoContent());
        collection(alice, bob).andExpect(status().isNotFound());
        collection(bob, alice).andExpect(status().isConflict());
        leaderboard(bob).andExpect(status().isConflict());
        mockMvc.perform(get("/api/gacha/leaderboard")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/gacha/players/" + alice.id())).andExpect(status().isUnauthorized());
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private ResultActions leaderboard(Player viewer) throws Exception {
        return mockMvc.perform(get("/api/gacha/leaderboard").cookie(viewer.cookie()));
    }

    private ResultActions collection(Player viewer, Player player) throws Exception {
        return mockMvc.perform(get("/api/gacha/players/" + player.id()).cookie(viewer.cookie()));
    }

    private void owns(Player player, long itemId, Instant unlockedAt) {
        jdbcTemplate.update(
                "INSERT INTO gacha_owned_item (user_id, item_id, unlocked_at) VALUES (?, ?, ?)",
                player.id(),
                itemId,
                Timestamp.from(unlockedAt));
    }

    /** @param rarity its place, 0 for the most common one */
    private long item(String name, int rarity) {
        Long imageId = jdbcTemplate.queryForObject(
                "INSERT INTO image (content_type, size_bytes, sha256, data) VALUES ('image/png', 1, repeat('0', 64), '\\x00') RETURNING id",
                Long.class);
        return jdbcTemplate.queryForObject(
                "INSERT INTO gacha_item (name, description, rarity_id, image_id) VALUES (?, 'Something',"
                        + " (SELECT id FROM gacha_rarity ORDER BY position OFFSET ? LIMIT 1), ?) RETURNING id",
                Long.class,
                name,
                rarity,
                imageId);
    }
}
