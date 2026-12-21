package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

class AdminQueueIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void startTheSession() {
        startSession();
    }

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;

    @BeforeEach
    void logInAsAdmin() throws Exception {
        admin = adminAccessCookie();
    }

    @Test
    void kickingAPlayingPlayerRecordsTheKickAndGivesTheSeatToTheNext() throws Exception {
        long maimai = activity("maimai", 1, 30);
        Player alice = player("alice");
        Player bob = player("bob");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(bob, maimai, "join");
        mutableClock.advance(Duration.ofSeconds(40));

        admin(maimai, "kick", alice)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")));

        assertThat(jdbcTemplate.queryForMap("SELECT end_reason, played_seconds, counted FROM queue_play"))
                .containsEntry("end_reason", "KICKED")
                .containsEntry("played_seconds", 40L)
                .containsEntry("counted", true);
    }

    @Test
    void kickingAPlayerHoldingAnOfferOrWaitingRemovesThem() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Player alice = player("alice");
        Player bob = player("bob");
        Player carol = player("carol");
        act(alice, maimai, "join");
        act(bob, maimai, "join");
        act(carol, maimai, "join");

        admin(maimai, "kick", carol).andExpect(jsonPath("$.waiting[*].username", contains("bob")));
        admin(maimai, "kick", alice)
                .andExpect(jsonPath("$.offered[*].username", contains("bob")))
                .andExpect(jsonPath("$.waiting", empty()));
        admin(maimai, "kick", alice)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That player is not in this queue"));
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_play", Integer.class))
                .isZero();
    }

    @Test
    void addingPutsThePlayerInTheQueueAndOffersAFreeSeat() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Player alice = player("alice");
        Player bob = player("bob");

        admin(maimai, "add", alice).andExpect(jsonPath("$.offered[*].username", contains("alice")));
        admin(maimai, "add", bob).andExpect(jsonPath("$.waiting[*].username", contains("bob")));
        admin(maimai, "add", bob)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That player is already in this queue"));
        mockMvc.perform(post("/api/admin/activities/" + maimai + "/queue/add/999999")
                        .cookie(admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void setPlayingTakesAFreeSeatOrTheOfferedOneButNeverExceedsTheSeats() throws Exception {
        long sdvx = activity("sdvx", 2, 0);
        Player alice = player("alice");
        Player bob = player("bob");
        Player carol = player("carol");
        act(alice, sdvx, "join"); // offered seat 1
        act(bob, sdvx, "join"); // offered seat 2
        act(carol, sdvx, "join"); // waiting

        admin(sdvx, "set-playing", alice).andExpect(jsonPath("$.playing[*].username", contains("alice")));
        admin(sdvx, "set-playing", carol)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("No free seat: kick someone first"));
        admin(sdvx, "set-playing", alice)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That player is already playing here"));

        admin(sdvx, "kick", bob).andExpect(jsonPath("$.offered[*].username", contains("carol")));
        admin(sdvx, "set-playing", carol).andExpect(jsonPath("$.playing[*].username", contains("alice", "carol")));
    }

    @Test
    void setPlayingAPlayerWhoIsNotInTheQueueAddsThemPlaying() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Player alice = player("alice");

        admin(maimai, "set-playing", alice)
                .andExpect(jsonPath("$.playing[*].username", contains("alice")))
                .andExpect(jsonPath("$.playing[0].playStartedAt").isString());
    }

    @Test
    void setPlayingAPlayerWhoPlaysElsewhereEndsThatPlayAsASwitchWithoutACooldown() throws Exception {
        long chunithm = activity("chunithm", 1, 0);
        long maimai = activity("maimai", 1, 0);
        Player alice = player("alice");
        act(alice, chunithm, "join");
        act(alice, chunithm, "accept");

        admin(maimai, "set-playing", alice).andExpect(jsonPath("$.playing[*].username", contains("alice")));

        assertThat(jdbcTemplate.queryForMap("SELECT activity_id, end_reason FROM queue_play"))
                .containsEntry("activity_id", chunithm)
                .containsEntry("end_reason", "SWITCHED_ACTIVITY");
        assertThat(jdbcTemplate.queryForObject("SELECT count(*) FROM queue_cooldown", Integer.class))
                .isZero();
    }

    @Test
    void adminQueueEndpointsAndTheUserListAreForAdminsOnly() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Player alice = player("alice");

        for (String action : new String[] {"kick", "add", "set-playing", "prioritize"}) {
            mockMvc.perform(post("/api/admin/activities/" + maimai + "/queue/" + action + "/" + alice.id())
                            .cookie(alice.cookie()))
                    .andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/admin/users").cookie(alice.cookie())).andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/users").cookie(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].username", contains("alice", "test-admin")));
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

    private Player player(String username) throws Exception {
        MockHttpServletResponse registration = registerPlayer(username, "player-password");
        return new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
    }

    private ResultActions act(Player player, long activityId, String action) throws Exception {
        return mockMvc.perform(
                post("/api/activities/" + activityId + "/queue/" + action).cookie(player.cookie()));
    }

    private ResultActions admin(long activityId, String action, Player player) throws Exception {
        return mockMvc.perform(post("/api/admin/activities/" + activityId + "/queue/" + action + "/" + player.id())
                .cookie(admin));
    }

    private record Player(long id, Cookie cookie) {}
}
