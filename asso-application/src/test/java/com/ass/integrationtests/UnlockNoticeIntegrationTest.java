package com.ass.integrationtests;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/** What the notice about new unlocks reads, and closing it (achievements spec, A-D12). */
class UnlockNoticeIntegrationTest extends AbstractIntegrationTest {

    private static final String UNSEEN = "/api/achievements/unseen";
    private static final String SEEN = "/api/achievements/seen";

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;
    private Player alice;
    private Player bob;

    private record Player(long id, Cookie cookie) {}

    @BeforeEach
    void createPlayers() throws Exception {
        admin = adminAccessCookie();
        alice = player("alice");
        bob = player("bob");
    }

    @Test
    void anUnlockIsAnnouncedUntilThePlayerClosesIt() throws Exception {
        give("Champion", alice);

        unseen(alice)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Champion"))
                .andExpect(jsonPath("$[0].statistic").value("GIVEN_BY_ADMIN"))
                .andExpect(jsonPath("$[0].scope").isEmpty())
                .andExpect(jsonPath("$[0].activityName").isEmpty())
                .andExpect(jsonPath("$[0].reward").value(500));
        unseen(bob).andExpect(jsonPath("$").isEmpty());

        close(alice, newest(alice)).andExpect(status().isNoContent());

        unseen(alice).andExpect(jsonPath("$").isEmpty());
        // Seen or not, the achievement itself stays.
        perform(get("/api/achievements"), alice.cookie(), null)
                .andExpect(jsonPath("$.achievements[0].levels[0].unlockedAt").isNotEmpty());
    }

    @Test
    void aCycleNamesItsActivityAndEveryLevelItReached() throws Exception {
        long maimai = queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name("maimai")
                        .capacity(1)
                        .minimumCycleSeconds(0)
                        .build())
                .id();
        jdbcTemplate.update(
                "INSERT INTO queue_play (activity_id, user_id, started_at, ended_at, played_seconds, counted, end_reason)"
                        + " SELECT ?, ?, now(), now(), 60, true, 'DONE' FROM generate_series(1, 3)",
                maimai,
                alice.id());

        createRule(
                "Regular",
                "CYCLES",
                "ANY_ACTIVITY",
                "{\"threshold\":1,\"reward\":100},{\"threshold\":3,\"reward\":300}");

        unseen(alice)
                .andExpect(jsonPath("$[*].threshold", contains(3, 1)))
                .andExpect(jsonPath("$[*].reward", contains(300, 100)))
                .andExpect(jsonPath("$[0].scope").value("ANY_ACTIVITY"))
                .andExpect(jsonPath("$[0].activityName").value("maimai"));
    }

    @Test
    void oneUnlockedWhileThePlayerReadsIsStillAnnounced() throws Exception {
        give("First", alice);
        long shown = newest(alice);
        give("Second", alice);

        unseen(alice).andExpect(jsonPath("$[*].name", contains("Second", "First")));
        close(alice, shown).andExpect(status().isNoContent());

        unseen(alice).andExpect(jsonPath("$[*].name", contains("Second")));
    }

    @Test
    void aPlayerOnlyClosesTheirOwn() throws Exception {
        give("Champion", alice);

        close(bob, newest(alice)).andExpect(status().isNoContent());

        unseen(alice).andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void withoutTheMetaGameNothingIsAnnouncedAndNothingIsLost() throws Exception {
        give("Champion", alice);
        long shown = newest(alice);
        metaGame(alice, false);

        perform(get(UNSEEN), alice.cookie(), null).andExpect(status().isConflict());
        close(alice, shown).andExpect(status().isConflict());

        metaGame(alice, true);
        unseen(alice).andExpect(jsonPath("$[*].name", contains("Champion")));
    }

    @Test
    void closingNeedsALoginAndSaysUpToWhich() throws Exception {
        mockMvc.perform(get(UNSEEN)).andExpect(status().isUnauthorized());
        mockMvc.perform(post(SEEN).contentType(MediaType.APPLICATION_JSON).content("{\"lastUnlockId\":1}"))
                .andExpect(status().isUnauthorized());
        perform(post(SEEN), alice.cookie(), "{}").andExpect(status().isBadRequest());
    }

    private long createRule(String name, String statistic, String scope, String levels) throws Exception {
        String rule = String.format(
                "{\"name\":\"%s\",\"statistic\":\"%s\",\"scope\":%s,\"resetsAfterPrestige\":false,\"secret\":false,"
                        + "\"levels\":[%s]}",
                name, statistic, scope == null ? null : "\"" + scope + "\"", levels);
        String body = perform(post("/api/admin/achievements"), admin, rule)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return ((Number) JsonPath.read(body, "$.id")).longValue();
    }

    private void give(String name, Player player) throws Exception {
        long id = createRule(name, "GIVEN_BY_ADMIN", null, "{\"threshold\":1,\"reward\":500}");
        perform(post("/api/admin/achievements/" + id + "/give"), admin, "{\"userId\":" + player.id() + "}")
                .andExpect(status().isNoContent());
    }

    private ResultActions unseen(Player player) throws Exception {
        return perform(get(UNSEEN), player.cookie(), null).andExpect(status().isOk());
    }

    private long newest(Player player) throws Exception {
        String body = unseen(player).andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(body, "$[0].unlockId")).longValue();
    }

    private ResultActions close(Player player, long lastUnlockId) throws Exception {
        return perform(post(SEEN), player.cookie(), "{\"lastUnlockId\":" + lastUnlockId + "}");
    }

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private void metaGame(Player player, boolean on) throws Exception {
        perform(put("/api/users/me/meta-game"), player.cookie(), "{\"metaGameOptIn\":" + on + "}")
                .andExpect(status().isNoContent());
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, Cookie cookie, String json) throws Exception {
        request.cookie(cookie);
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mockMvc.perform(request);
    }
}
