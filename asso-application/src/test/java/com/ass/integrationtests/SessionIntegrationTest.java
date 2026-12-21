package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import com.ass.queue.QueueService;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/** Starts without a session, unlike the other queue tests. */
class SessionIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueService queueService;

    private Cookie admin;

    @BeforeEach
    void logInAsAdmin() throws Exception {
        admin = adminAccessCookie();
    }

    @Test
    void withoutASessionQueueActionsAreRefusedButActivitiesCanBePrepared() throws Exception {
        MockHttpServletResponse alice = registerPlayer("alice", "player-password");
        mockMvc.perform(post("/api/admin/activities")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"maimai\",\"capacity\":1,\"minimumCycleSeconds\":0}"))
                .andExpect(status().isCreated());
        long maimai = queueFacade.listAllActivities().getFirst().id();
        mockMvc.perform(put("/api/admin/activities/" + maimai)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"maimai\",\"capacity\":2,\"minimumCycleSeconds\":0,\"enabled\":true}"))
                .andExpect(status().isOk());

        act(alice.getCookie("access_token"), maimai, "join")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No session is running"));
        mockMvc.perform(post("/api/admin/activities/" + maimai + "/queue/add/" + registeredPlayerId(alice))
                        .cookie(admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No session is running"));
        assertThat(queueService.expireNextTurnOffer()).isFalse();
        mockMvc.perform(get("/api/sessions/current").cookie(admin))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("No session is running"));
    }

    @Test
    void oneSessionAtATime() throws Exception {
        mockMvc.perform(post("/api/admin/sessions/end").cookie(admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No session is running"));
        mockMvc.perform(post("/api/admin/sessions/start").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(true))
                .andExpect(jsonPath("$.startedAt").isString());
        mockMvc.perform(post("/api/admin/sessions/start").cookie(admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("A session is already running"));
        mockMvc.perform(post("/api/admin/sessions/end").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.running").value(false))
                .andExpect(jsonPath("$.endedAt").isString());
    }

    @Test
    void endingTheSessionKicksEveryoneRecordsThePlaysAndResetsTheQueues() throws Exception {
        long maimai = activity("maimai", 30);
        long chunithm = activity("chunithm", 0);
        queueFacade.startSession();
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        Cookie carol = player("carol");
        Cookie dave = player("dave");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(bob, maimai, "join"); // waiting
        act(dave, chunithm, "join");
        act(dave, chunithm, "accept");
        act(dave, chunithm, "done"); // nobody waiting: courtesy cooldown on chunithm
        act(carol, chunithm, "join"); // holds the offer
        mutableClock.advance(Duration.ofSeconds(40));

        mockMvc.perform(post("/api/admin/sessions/end").cookie(admin)).andExpect(status().isOk());

        assertThat(
                        jdbcTemplate.queryForList(
                                "SELECT end_reason, played_seconds, counted FROM queue_play WHERE end_reason = 'SESSION_ENDED'"))
                .singleElement()
                .satisfies(play -> {
                    assertThat(play.get("played_seconds")).isEqualTo(40L);
                    assertThat(play.get("counted")).isEqualTo(true);
                });
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_entry", Integer.class))
                .isZero();
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_cooldown", Integer.class))
                .isZero();
        mockMvc.perform(get("/api/activities/" + maimai + "/queue").cookie(bob))
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.waiting", empty()));
        act(bob, maimai, "join").andExpect(status().isConflict());
    }

    @Test
    void endingWhilePausedCountsPlayTimeOnlyUntilThePauseAndClearsThePause() throws Exception {
        long maimai = activity("maimai", 0);
        queueFacade.startSession();
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        mutableClock.advance(Duration.ofSeconds(20));
        queueFacade.pause();
        mutableClock.advance(Duration.ofMinutes(5));

        queueFacade.endSession();

        assertThat(jdbcTemplate.queryForObject("SELECT played_seconds FROM queue_play", Long.class))
                .isEqualTo(20L);
        assertThat(queueFacade.getStatus().pausedSince()).isNull();
    }

    @Test
    void theHistoryHoldsEachPlayersCountedCyclesPerActivityAndANewSessionStartsAtZero() throws Exception {
        long maimai = activity("maimai", 30);
        long chunithm = activity("chunithm", 30);
        long firstSession = queueFacade.startSession().id();
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        play(alice, maimai, 40);
        play(alice, maimai, 50);
        play(alice, maimai, 10); // shorter than the minimum: does not count
        play(bob, chunithm, 35);
        play(bob, maimai, 30);

        mockMvc.perform(get("/api/sessions/current").cookie(bob))
                .andExpect(jsonPath("$.session.running").value(true))
                .andExpect(jsonPath("$.totals", hasSize(3)));
        queueFacade.endSession();
        long secondSession = queueFacade.startSession().id();

        String history = mockMvc.perform(get("/api/sessions/" + firstSession).cookie(bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.session.running").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        List<Map<String, Object>> totals = JsonPath.read(history, "$.totals");
        assertThat(totals)
                .extracting(total -> total.get("username") + "/" + total.get("activityName") + "/" + total.get("cycles")
                        + "/" + total.get("playedSeconds"))
                .containsExactly("alice/maimai/2/90", "bob/chunithm/1/35", "bob/maimai/1/30");

        mockMvc.perform(get("/api/sessions/current").cookie(bob))
                .andExpect(jsonPath("$.session.id").value(secondSession))
                .andExpect(jsonPath("$.totals", empty()));
        mockMvc.perform(get("/api/sessions").cookie(bob))
                .andExpect(jsonPath("$[*].id", contains((int) secondSession, (int) firstSession)));
    }

    @Test
    void playersReadTheHistoryButOnlyAdminsStartAndEndSessions() throws Exception {
        Cookie alice = player("alice");

        mockMvc.perform(post("/api/admin/sessions/start").cookie(alice)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/sessions/end").cookie(alice)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/sessions").cookie(alice)).andExpect(status().isOk());
        mockMvc.perform(get("/api/sessions")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/sessions/999").cookie(alice)).andExpect(status().isNotFound());
    }

    private void play(Cookie player, long activityId, int seconds) throws Exception {
        act(player, activityId, "join");
        act(player, activityId, "accept");
        mutableClock.advance(Duration.ofSeconds(seconds));
        act(player, activityId, "done");
        mutableClock.advance(Duration.ofSeconds(11)); // past the courtesy cooldown
    }

    private long activity(String name, int minimumCycleSeconds) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(minimumCycleSeconds)
                        .build())
                .id();
    }

    private Cookie player(String username) throws Exception {
        return registerPlayer(username, "player-password").getCookie("access_token");
    }

    private ResultActions act(Cookie player, long activityId, String action) throws Exception {
        return mockMvc.perform(
                post("/api/activities/" + activityId + "/queue/" + action).cookie(player));
    }
}
