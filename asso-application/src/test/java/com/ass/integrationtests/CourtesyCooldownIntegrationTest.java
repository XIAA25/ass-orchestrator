package com.ass.integrationtests;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

class CourtesyCooldownIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void startTheSession() {
        startSession();
    }

    @Autowired
    private QueueFacade queueFacade;

    @Test
    void finishingWithNobodyWaitingBlocksRejoiningThatActivityForTenSeconds() throws Exception {
        long maimai = activity("maimai");
        long chunithm = activity("chunithm");
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(alice, maimai, "done");

        mutableClock.advance(Duration.ofSeconds(3));
        act(alice, maimai, "join")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Courtesy cooldown: 7 s remaining"));
        act(alice, chunithm, "join").andExpect(status().isOk());

        mutableClock.advance(Duration.ofSeconds(7));
        act(alice, maimai, "join").andExpect(status().isOk());
    }

    @Test
    void finishingWhileSomeoneWaitsStartsNoCooldown() throws Exception {
        long maimai = activity("maimai");
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(bob, maimai, "join");
        act(alice, maimai, "done");

        act(alice, maimai, "join").andExpect(status().isOk());
    }

    @Test
    void switchingAwayFromAnActivityNobodyWaitsForStartsACooldownOnIt() throws Exception {
        long maimai = activity("maimai");
        long chunithm = activity("chunithm");
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(alice, chunithm, "join");
        act(alice, chunithm, "accept"); // switch: alice leaves maimai

        act(alice, maimai, "join")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Courtesy cooldown: 10 s remaining"));
    }

    @Test
    void skippingOrLeavingStartsNoCooldown() throws Exception {
        long maimai = activity("maimai");
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "skip"); // alone: leaves the queue
        act(alice, maimai, "join").andExpect(status().isOk());
        act(alice, maimai, "leave");
        act(alice, maimai, "join").andExpect(status().isOk());
    }

    @Test
    void anAdminAddIgnoresTheCooldown() throws Exception {
        Cookie admin = adminAccessCookie();
        long maimai = activity("maimai");
        MockHttpServletResponse registration = registerPlayer("alice", "player-password");
        Cookie alice = registration.getCookie("access_token");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(alice, maimai, "done");

        mockMvc.perform(post("/api/admin/activities/" + maimai + "/queue/add/" + registeredPlayerId(registration))
                        .cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offered[*].username", contains("alice")));
    }

    @Test
    void timeSpentPausedDoesNotCountForTheCooldown() throws Exception {
        long maimai = activity("maimai");
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(alice, maimai, "done");

        mutableClock.advance(Duration.ofSeconds(4));
        queueFacade.pause();
        mutableClock.advance(Duration.ofMinutes(3));
        queueFacade.resume();

        act(alice, maimai, "join")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Courtesy cooldown: 6 s remaining"));
    }

    private long activity(String name) {
        return queueFacade
                .createActivity(ActivityBuilder.builder().name(name).capacity(1).build())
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
