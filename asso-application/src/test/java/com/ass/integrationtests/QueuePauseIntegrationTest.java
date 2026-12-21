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
import com.ass.queue.QueueService;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

class QueuePauseIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void startTheSession() {
        startSession();
    }

    private static final String PAUSED = "The queues are paused";

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueService queueService;

    @Test
    void pausingBlocksEveryQueueActionForPlayersAndAdminsAndActivityEdits() throws Exception {
        Cookie admin = adminAccessCookie();
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        long bob = playerId("bob");
        act(alice, maimai, "join");

        mockMvc.perform(post("/api/admin/queue/pause").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paused").value(true))
                .andExpect(jsonPath("$.pausedSince").isString());

        for (String action : new String[] {"join", "leave", "accept", "skip", "done"}) {
            act(alice, maimai, action)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value(PAUSED));
        }
        for (String action : new String[] {"kick", "add", "set-playing"}) {
            mockMvc.perform(post("/api/admin/activities/" + maimai + "/queue/" + action + "/" + bob)
                            .cookie(admin))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value(PAUSED));
        }
        mockMvc.perform(put("/api/admin/activities/" + maimai)
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"maimai\",\"capacity\":2,\"minimumCycleSeconds\":0,\"enabled\":true}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(PAUSED));
        // Creating an activity touches no queue, so it stays possible.
        mockMvc.perform(post("/api/admin/activities")
                        .cookie(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"chunithm\",\"capacity\":1,\"minimumCycleSeconds\":0}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/queue/status").cookie(alice))
                .andExpect(jsonPath("$.paused").value(true));
        mockMvc.perform(get(queuePath(maimai)).cookie(alice))
                .andExpect(jsonPath("$.pausedSince").isString());

        mockMvc.perform(post("/api/admin/queue/resume").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paused").value(false));
        act(alice, maimai, "accept").andExpect(status().isOk());
    }

    @Test
    void timeSpentPausedDoesNotCountForThePlayTime() throws Exception {
        long maimai = activity("maimai", 1, 30);
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");

        mutableClock.advance(Duration.ofSeconds(20));
        queueFacade.pause();
        mutableClock.advance(Duration.ofMinutes(10));
        queueFacade.resume();
        mutableClock.advance(Duration.ofSeconds(20));
        act(alice, maimai, "done");

        assertThat(jdbcTemplate.queryForMap("SELECT played_seconds, counted FROM queue_play"))
                .containsEntry("played_seconds", 40L)
                .containsEntry("counted", true);
    }

    @Test
    void turnOfferDeadlinesStandStillWhilePaused() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, maimai, "join");
        act(bob, maimai, "join");

        mutableClock.advance(Duration.ofSeconds(10));
        queueFacade.pause();
        mutableClock.advance(Duration.ofMinutes(5));
        assertThat(queueService.expireNextTurnOffer())
                .as("nothing expires while paused")
                .isFalse();
        queueFacade.resume();

        mutableClock.advance(Duration.ofSeconds(109)); // 10 + 109 = 119 running seconds
        assertThat(queueService.expireNextTurnOffer()).isFalse();
        mutableClock.advance(Duration.ofSeconds(1));
        assertThat(queueService.expireNextTurnOffer()).isTrue();
        mockMvc.perform(get(queuePath(maimai)).cookie(alice))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")));
    }

    @Test
    void pausingTwiceKeepsTheFirstPauseTimeAndResumingWhileRunningChangesNothing() throws Exception {
        Cookie admin = adminAccessCookie();
        String first = mockMvc.perform(post("/api/admin/queue/pause").cookie(admin))
                .andReturn()
                .getResponse()
                .getContentAsString();
        mutableClock.advance(Duration.ofSeconds(30));
        String second = mockMvc.perform(post("/api/admin/queue/pause").cookie(admin))
                .andReturn()
                .getResponse()
                .getContentAsString();
        assertThat(second).isEqualTo(first);

        mockMvc.perform(post("/api/admin/queue/resume").cookie(admin))
                .andExpect(jsonPath("$.paused").value(false));
        mockMvc.perform(post("/api/admin/queue/resume").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paused").value(false));
    }

    @Test
    void onlyAdminsPauseAndResume() throws Exception {
        Cookie alice = player("alice");

        mockMvc.perform(post("/api/admin/queue/pause").cookie(alice)).andExpect(status().isForbidden());
        mockMvc.perform(post("/api/admin/queue/resume").cookie(alice)).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/queue/status")).andExpect(status().isUnauthorized());
    }

    private long activity(String name, int capacity, int minimumCycleSeconds) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(capacity)
                        .minimumCycleSeconds(minimumCycleSeconds)
                        .build())
                .id();
    }

    private Cookie player(String username) throws Exception {
        return registerPlayer(username, "player-password").getCookie("access_token");
    }

    private long playerId(String username) throws Exception {
        return registeredPlayerId(registerPlayer(username, "player-password"));
    }

    private ResultActions act(Cookie player, long activityId, String action) throws Exception {
        return mockMvc.perform(post(queuePath(activityId) + "/" + action).cookie(player));
    }

    private static String queuePath(long activityId) {
        return "/api/activities/" + activityId + "/queue";
    }
}
