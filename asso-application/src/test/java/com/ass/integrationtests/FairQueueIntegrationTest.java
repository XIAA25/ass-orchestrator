package com.ass.integrationtests;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.ResultActions;

/**
 * The fair queue through the API: placement on join (fewest cycles first, ties first-in first-out), forgiven
 * cycles for players far behind the activity's pace (the highest count reached this session; maximum catch-up 1,
 * the default), catch-up counters and the admin priority.
 * Activities have one seat and no minimum cycle time, so every play counts.
 */
class FairQueueIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    private QueueFacade queueFacade;

    private Cookie admin;

    private final Map<String, Player> playersByName = new HashMap<>();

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
        // All four take turns to 3 cycles each; C leaves to talk; A, B and D take turns to 5.
        startPlaying(a, maimai);
        act(b, maimai, "join").andExpect(status().isOk());
        act(c, maimai, "join").andExpect(status().isOk());
        act(d, maimai, "join").andExpect(status().isOk());
        Player playing = playTurns(maimai, a, 12);
        act(c, maimai, "leave").andExpect(status().isOk());
        playTurns(maimai, playing, 6);

        // C has 3 cycles, the pace is 5: C is counted as 4 (1 forgiven) and goes in front.
        act(c, maimai, "join")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waiting[*].username", contains("cid", "bob", "dan")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(3))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(1))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(1))
                .andExpect(jsonPath("$.waiting[1].cycles").value(5))
                .andExpect(jsonPath("$.waiting[1].catchUps").value(0))
                .andExpect(jsonPath("$.playing[0].cycles").value(5));

        act(a, maimai, "done").andExpect(status().isOk());
        act(c, maimai, "accept").andExpect(status().isOk());
        act(a, maimai, "join") // 6 cycles: behind B and D, who have 5
                .andExpect(jsonPath("$.waiting[*].username", contains("bob", "dan", "ann")));
        act(c, maimai, "done").andExpect(status().isOk()); // the seat goes to B
        // C counts 4 + 1 = 5: level with D, so behind D, but still in front of A (6). B already holds the seat.
        act(c, maimai, "join")
                .andExpect(jsonPath("$.offered[*].username", contains("bob")))
                .andExpect(jsonPath("$.waiting[*].username", contains("dan", "cid", "ann")))
                .andExpect(jsonPath("$.waiting[1].cycles").value(4))
                .andExpect(jsonPath("$.waiting[1].forgivenCycles").value(1))
                .andExpect(jsonPath("$.waiting[1].catchUps").value(2));
    }

    @Test
    void aLateArrivalHasTheGapBeyondTheMaximumCatchUpForgiven() throws Exception {
        long maimai = activity("maimai");
        Player a = player("ann");
        Player b = player("bob");
        Player nora = player("nora");
        startPlaying(a, maimai);
        act(b, maimai, "join").andExpect(status().isOk());
        playTurns(maimai, a, 10); // 5 cycles each; A is on the seat again
        // Nora has 0, the pace is 5: she is counted as 4 (5 - 1), so 4 cycles are forgiven.
        act(nora, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "bob")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(0))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(4))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(1));

        act(a, maimai, "done").andExpect(status().isOk());
        act(nora, maimai, "accept").andExpect(status().isOk());
        act(a, maimai, "join").andExpect(status().isOk()); // 6 cycles, behind B
        act(nora, maimai, "done").andExpect(status().isOk()); // the seat goes to B
        // Nora counts 1 + 4 = 5: within 1 of the pace (A, 6), so nothing more is forgiven; still in front of A.
        act(nora, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "ann")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(1))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(4))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(2));
    }

    @Test
    void anAdminAddPlacesThePlayerLikeAJoin() throws Exception {
        long maimai = activity("maimai");
        Player ann = player("ann");
        Player bob = player("bob");
        Player nora = player("nora");
        startPlaying(ann, maimai);
        act(bob, maimai, "join").andExpect(status().isOk());
        playTurns(maimai, ann, 10); // 5 cycles each; Ann is on the seat again

        admin(maimai, "add", nora)
                .andExpect(jsonPath("$.waiting[*].username", contains("nora", "bob")))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(4))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(1));
    }

    @Test
    void friendsArrivingTogetherAreForgivenAlikeAndPlayInTheirOrderOfArrival() throws Exception {
        long maimai = activity("maimai");
        Player ann = player("ann");
        Player bob = player("bob");
        Player first = player("first");
        Player second = player("second");
        startPlaying(ann, maimai);
        act(bob, maimai, "join").andExpect(status().isOk());
        playTurns(maimai, ann, 10); // 5 cycles each; Ann is on the seat again
        act(first, maimai, "join").andExpect(status().isOk());
        // Both are compared with the pace (5): forgiven alike, in their order of arrival.
        act(second, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("first", "second", "bob")))
                .andExpect(jsonPath("$.waiting[*].forgivenCycles", contains(4, 4, 0)));
    }

    @Test
    void playersWhoLeftStillSetThePaceAndGetTheCatchUpWhenTheyComeBack() throws Exception {
        long maimai = activity("maimai");
        Player ann = player("ann");
        Player bob = player("bob");
        Player cid = player("cid");
        Player dan = player("dan");
        startPlaying(ann, maimai);
        act(bob, maimai, "join").andExpect(status().isOk());
        playTurns(maimai, ann, 9); // Ann 5, Bob 4 and on the seat
        act(ann, maimai, "leave").andExpect(status().isOk());
        act(bob, maimai, "done").andExpect(status().isOk()); // Bob 5

        // Ann and Bob have left. Cid and Dan arrive: measured against the pace (5), not against each other.
        act(cid, maimai, "join")
                .andExpect(jsonPath("$.offered[*].username", contains("cid")))
                .andExpect(jsonPath("$.offered[0].forgivenCycles").value(4));
        act(cid, maimai, "accept").andExpect(status().isOk());
        act(dan, maimai, "join")
                .andExpect(jsonPath("$.waiting[*].username", contains("dan")))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(4));
        // Cid and Dan take turns: 4 plays for Cid (count 8), 3 for Dan (count 7), and Dan is on the seat.
        playTurns(maimai, cid, 7);

        // Ann comes back with 5, 3 behind the pace (Cid, 8): counted as 7 (2 forgiven), in front of Cid.
        act(ann, maimai, "join")
                .andExpect(jsonPath("$.playing[*].username", contains("dan")))
                .andExpect(jsonPath("$.waiting[*].username", contains("ann", "cid")))
                .andExpect(jsonPath("$.waiting[0].cycles").value(5))
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(2))
                .andExpect(jsonPath("$.waiting[0].catchUps").value(1))
                .andExpect(jsonPath("$.waiting[1].cycles").value(4))
                .andExpect(jsonPath("$.waiting[1].forgivenCycles").value(4));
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
                .andExpect(jsonPath("$.waiting[0].forgivenCycles").value(4));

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

    /**
     * Players take turns on a one-seat activity, as on a real evening: {@code plays} times, the player on the seat
     * finishes, the player offered the seat accepts, and the one who finished rejoins.
     *
     * @return the player on the seat afterwards
     */
    private Player playTurns(long activityId, Player playing, int plays) throws Exception {
        Player current = playing;
        for (int play = 0; play < plays; play++) {
            String next = JsonPath.read(
                    act(current, activityId, "done")
                            .andExpect(status().isOk())
                            .andReturn()
                            .getResponse()
                            .getContentAsString(),
                    "$.offered[0].username");
            act(playersByName.get(next), activityId, "accept").andExpect(status().isOk());
            act(current, activityId, "join").andExpect(status().isOk());
            current = playersByName.get(next);
        }
        return current;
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
        Player player = new Player(registeredPlayerId(registration), registration.getCookie("access_token"));
        playersByName.put(username, player);
        return player;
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
