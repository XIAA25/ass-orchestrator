package com.ass.integrationtests;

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

/**
 * The fair queue through the API: placement on join (fewest cycles first, ties first-in first-out), forgiven
 * cycles for players far behind the highest count (maximum catch-up 2, the default), catch-up counters and the
 * admin priority.
 * Activities have one seat and no minimum cycle time, so every play counts.
 */
class FairQueueIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;

    @BeforeEach
    void startTheSessionAndLogInAsAdmin() throws Exception {
        startSession();
        admin = adminAccessCookie();
    }

    @Test
    void referenceScenarioThePlayerWhoSteppedAwayCatchesUpWithoutWaitingAFullRound() throws Exception {
        long maimai = activity("maimai");
        Player a = player("ann");
        Player b = player("bob");
        Player c = player("cid");
        Player d = player("dan");
        playAlone(a, maimai, 5);
        playAlone(b, maimai, 5);
        playAlone(c, maimai, 3);
        playAlone(d, maimai, 5);

        startPlaying(a, maimai);
        act(b, maimai, "join").andExpect(status().isOk());
        act(d, maimai, "join").andExpect(status().isOk());
        // C has 3 cycles, the others 5: only 2 behind, so nothing is forgiven, and C goes in front.
        act(c, maimai, "join")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waiting[*].username", contains("cid", "bob", "dan")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(3))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(0))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(1))
                .andExpect(jsonPath("$.waiting[1].cycles").value(5))
                .andExpect(jsonPath("$.waiting[1].catchUps").value(0))
                .andExpect(jsonPath("$.playing[0].cycles").value(5));

        act(a, maimai, "done").andExpect(status().isOk());
        act(c, maimai, "accept").andExpect(status().isOk());
        act(a, maimai, "join") // 6 cycles: behind B and D, who have 5
                .andExpect(jsonPath("$.waiting[*].username", contains("bob", "dan", "ann")));
        act(c, maimai, "done").andExpect(status().isOk()); // the seat goes to B
        // C has 4: still behind D (5), so C goes in front of D again. B already holds the seat.
        act(c, maimai, "join")
                .andExpect(jsonPath("$.offered[*].username", contains("bob")))
                .andExpect(jsonPath("$.waiting[*].username", contains("cid", "dan", "ann")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(4))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(2));
    }

    @Test
    void aLateArrivalHasTheGapBeyondTheMaximumCatchUpForgiven() throws Exception {
        long maimai = activity("maimai");
        Player a = player("ann");
        Player b = player("bob");
        Player nora = player("nora");
        playAlone(a, maimai, 5);
        playAlone(b, maimai, 5);

        startPlaying(a, maimai);
        act(b, maimai, "join").andExpect(status().isOk());
        // Nora has 0, the highest other count is 5: she is counted as 3 (5 - 2), so 3 cycles are forgiven.
        act(nora, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "bob")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(0))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(3))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(1));

        act(a, maimai, "done").andExpect(status().isOk());
        act(nora, maimai, "accept").andExpect(status().isOk());
        act(a, maimai, "join").andExpect(status().isOk()); // 6 cycles, behind B
        act(nora, maimai, "done").andExpect(status().isOk()); // the seat goes to B
        // Nora counts 1 + 3 = 4: within 2 of the highest (B, 5), so nothing more is forgiven; still in front of A.
        act(nora, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "ann")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(1))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(3))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(2));
    }

    @Test
    void friendsArrivingTogetherAreForgivenAlikeAndPlayInTheirOrderOfArrival() throws Exception {
        long maimai = activity("maimai");
        Player ann = player("ann");
        Player bob = player("bob");
        Player first = player("first");
        Player second = player("second");
        playAlone(ann, maimai, 5);
        playAlone(bob, maimai, 5);

        startPlaying(ann, maimai);
        act(bob, maimai, "join").andExpect(status().isOk());
        act(first, maimai, "join").andExpect(status().isOk());
        // Compared with the highest count (5), not with the first friend's forgiven count (3).
        act(second, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("first", "second", "bob")))
                .andExpect(jsonPath("$.waiting[*].forgivenCycles", contains(3, 3, 0)));
    }

    @Test
    void anAdminPriorityPutsAWaitingPlayerFirstForOneTurn() throws Exception {
        long maimai = activity("maimai");
        Player host = player("host");
        Player x = player("xia");
        Player y = player("yan");
        Player z = player("zed");
        Player newcomer = player("newcomer");
        playAlone(x, maimai, 1);
        playAlone(y, maimai, 1);
        playAlone(z, maimai, 1);

        startPlaying(host, maimai);
        act(x, maimai, "join").andExpect(status().isOk());
        act(y, maimai, "join").andExpect(status().isOk());
        act(z, maimai, "join").andExpect(status().isOk());
        admin(maimai, "prioritize", z)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waiting[*].username", contains("zed", "xia", "yan")))
                .andExpect(jsonPath("$.waiting[*].prioritized", contains(true, false, false)));
        // Prioritizing again changes nothing.
        admin(maimai, "prioritize", z).andExpect(jsonPath("$.waiting[*].username", contains("zed", "xia", "yan")));
        // The newcomer (0 cycles) goes in front of everyone with 1 cycle, but not in front of Z.
        act(newcomer, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("zed", "newcomer", "xia", "yan")));

        act(host, maimai, "done").andExpect(status().isOk());
        // Z holds the offer: only waiting players can be prioritized, and it was for this turn.
        admin(maimai, "prioritize", z)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Only a waiting player can be prioritized"));
        act(z, maimai, "skip") // skipping gives the turn away, and the priority with it
                .andExpect(jsonPath("$.offered[*].username", contains("newcomer")))
                .andExpect(jsonPath("$.waiting[*].username", contains("zed", "xia", "yan")))
                .andExpect(jsonPath("$.waiting[*].prioritized", contains(false, false, false)));
        admin(maimai, "prioritize", host)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("That player is not in this queue"));
    }

    @Test
    void acceptingTheTurnEndsThePriority() throws Exception {
        long maimai = activity("maimai");
        Player host = player("host");
        Player x = player("xia");
        Player z = player("zed");
        startPlaying(host, maimai);
        act(x, maimai, "join").andExpect(status().isOk());
        act(z, maimai, "join").andExpect(status().isOk());
        admin(maimai, "prioritize", z).andExpect(jsonPath("$.waiting[*].username", contains("zed", "xia")));

        act(host, maimai, "done").andExpect(status().isOk());
        act(z, maimai, "accept")
                .andExpect(jsonPath("$.playing[*].username", contains("zed")))
                .andExpect(jsonPath("$.playing[0].prioritized").value(false));
    }

    @Test
    void aNewSessionStartsEveryoneAtZero() throws Exception {
        long maimai = activity("maimai");
        Player a = player("ann");
        Player nora = player("nora");
        playAlone(a, maimai, 5);
        startPlaying(a, maimai);
        act(nora, maimai, "join")
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(3));

        queueFacade.endSession();
        queueFacade.startSession();

        act(nora, maimai, "join")
                .andExpect(jsonPath("$.offered[0].username").value("nora"))
                .andExpect(jsonPath("$.offered[0].cycles").value(0))
                .andExpect(jsonPath("$.offered[0].forgivenCycles").value(0))
                .andExpect(jsonPath("$.offered[0].catchUps").value(0))
                .andExpect(jsonPath("$.waiting", empty()));
        mockMvc.perform(get("/api/activities/" + maimai + "/queue").cookie(a.cookie()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offered[0].cycles").value(0));
    }

    /** The player plays {@code cycles} counted plays on an activity nobody else is on. */
    private void playAlone(Player player, long activityId, int cycles) throws Exception {
        for (int cycle = 0; cycle < cycles; cycle++) {
            startPlaying(player, activityId);
            act(player, activityId, "done").andExpect(status().isOk());
            // Done with nobody waiting starts a courtesy cooldown: let it pass.
            mutableClock.advance(Duration.ofSeconds(11));
        }
    }

    /** The player joins an activity with a free seat and accepts the offer. */
    private void startPlaying(Player player, long activityId) throws Exception {
        act(player, activityId, "join").andExpect(status().isOk());
        act(player, activityId, "accept").andExpect(status().isOk());
    }

    private long activity(String name) {
        return queueFacade
                .createActivity(ActivityBuilder.builder()
                        .name(name)
                        .capacity(1)
                        .minimumCycleSeconds(0)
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
