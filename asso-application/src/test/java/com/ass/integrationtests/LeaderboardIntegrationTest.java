package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** What players see of each other, and what stays secret (achievements spec, A-D5 and A-D6). */
class LeaderboardIntegrationTest extends AbstractIntegrationTest {

    private static final String LEADERBOARD = "/api/achievements/leaderboard";
    private static final String PRESTIGE_LEADERBOARD = "/api/achievements/prestige-leaderboard";
    private static final String ONE_THREE = "[{\"threshold\":1,\"reward\":100},{\"threshold\":3,\"reward\":300}]";

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;
    private Player alice;
    private Player bob;
    private long maimai;

    private record Player(long id, Cookie cookie) {}

    @BeforeEach
    void createPlayersAndActivity() throws Exception {
        admin = adminAccessCookie();
        alice = player("alice");
        bob = player("bob");
        maimai = createActivity("maimai");
    }

    @Test
    void theFirstCountsPermanentAchievementsAndTheSecondPrestiges() throws Exception {
        Player carol = player("carol");
        Player dave = player("dave");
        player("nothing-yet");
        plays(alice, 1);
        plays(bob, 1);
        plays(carol, 3);
        plays(dave, 1);
        createRule("Regular", false, false, ONE_THREE);
        createRule("Again", true, false, ONE_THREE);
        prestigeThreshold(1);
        for (Player player : List.of(dave, bob)) {
            mutableClock.advance(Duration.ofSeconds(1));
            mockMvc.perform(post("/api/achievements/prestige").cookie(player.cookie()))
                    .andExpect(status().isOk());
        }

        // Repeatable achievements are not counted: carol has two permanent ones, not four. The others got theirs at the
        // same moment, when the achievement was added.
        mockMvc.perform(get(LEADERBOARD).cookie(alice.cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", contains("carol", "alice", "bob", "dave")))
                .andExpect(jsonPath("$[*].score", contains(2, 1, 1, 1)))
                .andExpect(jsonPath("$[*].rank", contains(1, 2, 2, 2)));
        // Dave was first.
        mockMvc.perform(get(PRESTIGE_LEADERBOARD).cookie(alice.cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", contains("dave", "bob")))
                .andExpect(jsonPath("$[*].score", contains(1, 1)))
                .andExpect(jsonPath("$[*].rank", contains(1, 2)));
    }

    @Test
    void bannedPlayersAndPlayersWithoutTheMetaGameAreNotOnItNorOpen() throws Exception {
        Player carol = player("carol");
        for (Player player : List.of(alice, bob, carol)) {
            plays(player, 1);
        }
        createRule("Regular", false, false, ONE_THREE);
        jdbcTemplate.update("UPDATE app_user SET banned_at = now() WHERE id = ?", bob.id());
        switchMetaGameOff(carol);

        mockMvc.perform(get(LEADERBOARD).cookie(alice.cookie()))
                .andExpect(jsonPath("$[*].username", contains("alice")));
        profile(alice, bob.id()).andExpect(status().isNotFound());
        profile(alice, carol.id()).andExpect(status().isNotFound());
        profile(alice, 999_999).andExpect(status().isNotFound());
    }

    @Test
    void withoutTheMetaGameOrALoginNobodyIsShown() throws Exception {
        switchMetaGameOff(alice);

        mockMvc.perform(get(LEADERBOARD).cookie(alice.cookie())).andExpect(status().isConflict());
        mockMvc.perform(get(PRESTIGE_LEADERBOARD).cookie(alice.cookie())).andExpect(status().isConflict());
        profile(alice, bob.id()).andExpect(status().isConflict());
        mockMvc.perform(get(LEADERBOARD)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/achievements/players/" + bob.id())).andExpect(status().isUnauthorized());
    }

    @Test
    void aPlayersPageShowsOnlyWhatTheyHave() throws Exception {
        plays(bob, 1);
        createRule("Regular", false, false, ONE_THREE);
        createRule("Again", true, false, ONE_THREE);

        profile(alice, bob.id())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"))
                .andExpect(jsonPath("$.permanentAchievements").value(1))
                .andExpect(jsonPath("$.achievements[*].name", contains("Again", "Regular")))
                .andExpect(jsonPath("$.achievements[*].resetsAfterPrestige", contains(true, false)))
                .andExpect(jsonPath("$.achievements[1].activityName").value("maimai"))
                .andExpect(jsonPath("$.achievements[1].levels[*].threshold", contains(1)))
                .andExpect(jsonPath("$.achievements[1].value").doesNotExist())
                .andExpect(jsonPath("$.hiddenSecrets").value(0));
    }

    @Test
    void aSecretIsOnlyCountedForWhoDoesNotHaveIt() throws Exception {
        plays(bob, 3);
        createRule("Hush", false, true, ONE_THREE);

        // Nothing at all about what they are: not the name, activity, numbers, reward, date or id.
        profile(alice, bob.id())
                .andExpect(jsonPath("$.permanentAchievements").value(2))
                .andExpect(jsonPath("$.achievements.length()").value(0))
                .andExpect(jsonPath("$.hiddenSecrets").value(2));
        String own = mine(alice);
        assertThat(own).doesNotContain("Hush");
        assertThat(JsonPath.<Integer>read(own, "$.achievements.length()")).isZero();
        assertThat(JsonPath.<Integer>read(own, "$.secretsLeft")).isEqualTo(2);
    }

    @Test
    void whoHasASecretSeesItButNotTheLevelsTheyLack() throws Exception {
        plays(alice, 1);
        plays(bob, 3);
        createRule("Hush", false, true, ONE_THREE);

        profile(alice, bob.id())
                .andExpect(jsonPath("$.achievements[*].name", contains("Hush")))
                .andExpect(jsonPath("$.achievements[0].secret").value(true))
                .andExpect(jsonPath("$.achievements[0].levels[*].threshold", contains(1)))
                .andExpect(jsonPath("$.hiddenSecrets").value(1));
        String own = mine(alice);
        assertThat(JsonPath.<List<Integer>>read(own, "$.achievements[0].levels[*].threshold"))
                .containsExactly(1);
        assertThat(JsonPath.<Integer>read(own, "$.secretsLeft")).isEqualTo(1);
        profile(bob, bob.id()).andExpect(jsonPath("$.hiddenSecrets").value(0));
    }

    @Test
    void aSecretThatIsOffIsNotLeftToFind() throws Exception {
        long id = createRule("Hush", false, true, ONE_THREE);
        assertThat(JsonPath.<Integer>read(mine(alice), "$.secretsLeft")).isEqualTo(2);

        mockMvc.perform(put("/api/admin/achievements/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rule("Hush", false, true, ONE_THREE).replaceFirst("}$", ",\"enabled\":false}")))
                .andExpect(status().isOk());

        assertThat(JsonPath.<Integer>read(mine(alice), "$.secretsLeft")).isZero();
    }

    @Test
    void onlyAPermanentAchievementCanBeSecretAndThatCanChangeLater() throws Exception {
        saveRule("Hush", true, true, ONE_THREE)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Only a permanent achievement can be secret"));

        plays(bob, 1);
        long id = createRule("Hush", false, true, ONE_THREE);
        mockMvc.perform(put("/api/admin/achievements/" + id)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rule("Hush", false, false, ONE_THREE).replaceFirst("}$", ",\"enabled\":true}")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.secret").value(false));

        profile(alice, bob.id()).andExpect(jsonPath("$.achievements[*].name", contains("Hush")));
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private ResultActions profile(Player viewer, long playerId) throws Exception {
        return mockMvc.perform(get("/api/achievements/players/" + playerId).cookie(viewer.cookie()));
    }

    private String mine(Player player) throws Exception {
        return mockMvc.perform(get("/api/achievements").cookie(player.cookie()))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
    }

    /** Cycles on any activity. */
    private static String rule(String name, boolean resets, boolean secret, String levels) {
        return String.format(
                "{\"name\":\"%s\",\"statistic\":\"CYCLES\",\"scope\":\"ANY_ACTIVITY\","
                        + "\"resetsAfterPrestige\":%b,\"secret\":%b,\"levels\":%s}",
                name, resets, secret, levels);
    }

    private ResultActions saveRule(String name, boolean resets, boolean secret, String levels) throws Exception {
        return mockMvc.perform(post("/api/admin/achievements")
                .cookie(admin)
                .contentType(MediaType.APPLICATION_JSON)
                .content(rule(name, resets, secret, levels)));
    }

    private long createRule(String name, boolean resets, boolean secret, String levels) throws Exception {
        String body = saveRule(name, resets, secret, levels)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void prestigeThreshold(int threshold) {
        jdbcTemplate.update("UPDATE achievement_settings SET prestige_threshold = ?", threshold);
    }

    private void switchMetaGameOff(Player player) throws Exception {
        mockMvc.perform(put("/api/users/me/meta-game")
                        .cookie(player.cookie())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"metaGameOptIn\":false}"))
                .andExpect(status().isNoContent());
    }

    private void plays(Player player, int cycles) {
        Timestamp now = Timestamp.from(mutableClock.instant());
        for (int cycle = 0; cycle < cycles; cycle++) {
            jdbcTemplate.update(
                    "INSERT INTO queue_play"
                            + " (activity_id, user_id, started_at, ended_at, played_seconds, counted, end_reason)"
                            + " VALUES (?, ?, ?, ?, 60, true, 'DONE')",
                    maimai,
                    player.id(),
                    now,
                    now);
        }
    }

    private long createActivity(String name) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        .build())
                .id();
    }
}
