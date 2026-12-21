package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.facades.QueueFacade;
import com.ass.queue.QueueService;
import jakarta.servlet.http.Cookie;
import java.sql.Timestamp;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.ResultActions;

class QueueIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void startTheSession() {
        startSession();
    }

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueService queueService;

    @Test
    void joiningAnEmptyActivityOffersTheSeatAndLaterPlayersWait() throws Exception {
        long maimai = activity("maimai", 1, 30);
        Cookie alice = player("alice");
        Cookie bob = player("bob");

        act(alice, maimai, "join")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offered[*].username", contains("alice")))
                .andExpect(jsonPath("$.offered[0].offerExpiresAt").isString());
        act(bob, maimai, "join").andExpect(jsonPath("$.waiting[*].username", contains("bob")));

        mockMvc.perform(get(queuePath(maimai)).cookie(bob))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.now").isString())
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.offered[*].username", contains("alice")))
                .andExpect(jsonPath("$.waiting[*].username", contains("bob")));
    }

    @Test
    void acceptStartsThePlayAndDoneAfterTheMinimumCountsAsACycle() throws Exception {
        long maimai = activity("maimai", 1, 30);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, maimai, "join");
        act(bob, maimai, "join");

        act(alice, maimai, "accept")
                .andExpect(jsonPath("$.playing[*].username", contains("alice")))
                .andExpect(jsonPath("$.playing[0].playStartedAt").isString());
        mockMvc.perform(get("/api/activities").cookie(bob))
                .andExpect(jsonPath("$[0].playing").value(1));

        mutableClock.advance(Duration.ofSeconds(45));
        act(alice, maimai, "done")
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")));

        assertThat(plays()).singleElement().satisfies(play -> {
            assertThat(play.get("played_seconds")).isEqualTo(45L);
            assertThat(play.get("counted")).isEqualTo(true);
            assertThat(play.get("end_reason")).isEqualTo("DONE");
        });
    }

    @Test
    void aPlayShorterThanTheMinimumIsKeptButDoesNotCount() throws Exception {
        long maimai = activity("maimai", 1, 30);
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");

        mutableClock.advance(Duration.ofSeconds(10));
        act(alice, maimai, "done");

        assertThat(plays()).singleElement().satisfies(play -> {
            assertThat(play.get("played_seconds")).isEqualTo(10L);
            assertThat(play.get("counted")).isEqualTo(false);
        });
    }

    @Test
    void theMinimumCycleTimeIsReadWhenThePlayEnds() throws Exception {
        long maimai = activity("maimai", 1, 30);
        Cookie alice = player("alice");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        mutableClock.advance(Duration.ofSeconds(45));

        queueFacade.updateActivity(maimai, settings("maimai", 1, 60, true));
        act(alice, maimai, "done");

        assertThat(plays())
                .singleElement()
                .satisfies(play -> assertThat(play.get("counted")).isEqualTo(false));
    }

    @Test
    void skipPutsThePlayerBehindTheNextWaitingPlayerAndAcceptingResetsTheCounter() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        Cookie carol = player("carol");
        act(alice, maimai, "join");
        act(bob, maimai, "join");
        act(carol, maimai, "join");

        act(alice, maimai, "skip")
                .andExpect(jsonPath("$.offered[*].username", contains("bob")))
                .andExpect(jsonPath("$.waiting[*].username", contains("alice", "carol")))
                .andExpect(jsonPath("$.waiting[0].skipCount").value(1));

        act(bob, maimai, "accept");
        act(bob, maimai, "done").andExpect(jsonPath("$.offered[*].username", contains("alice")));
        act(alice, maimai, "accept")
                .andExpect(jsonPath("$.playing[0].skipCount").value(0));
    }

    @Test
    void skipWithNobodyElseWaitingLeavesTheQueue() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        act(alice, maimai, "join");

        act(alice, maimai, "skip").andExpect(jsonPath("$.offered", empty())).andExpect(jsonPath("$.waiting", empty()));
    }

    @Test
    void anExpiredOfferCannotBeAcceptedAndIsSkipped() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, maimai, "join");
        act(bob, maimai, "join");

        mutableClock.advance(Duration.ofSeconds(119));
        assertThat(queueService.expireNextTurnOffer()).isFalse();

        mutableClock.advance(Duration.ofSeconds(1));
        act(alice, maimai, "accept")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Your turn offer has expired"));
        assertThat(queueService.expireNextTurnOffer()).isTrue();
        assertThat(queueService.expireNextTurnOffer()).isFalse();

        mockMvc.perform(get(queuePath(maimai)).cookie(alice))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")))
                .andExpect(jsonPath("$.waiting[*].username", contains("alice")))
                .andExpect(jsonPath("$.waiting[0].skipCount").value(1));
    }

    @Test
    void leavingWhileWaitingOrDecliningAnOffer() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        Cookie carol = player("carol");
        act(alice, maimai, "join");
        act(bob, maimai, "join");
        act(carol, maimai, "join");

        act(bob, maimai, "leave").andExpect(jsonPath("$.waiting[*].username", contains("carol")));
        act(alice, maimai, "leave")
                .andExpect(jsonPath("$.offered[*].username", contains("carol")))
                .andExpect(jsonPath("$.waiting", empty()));
    }

    @Test
    void actionsThePlayersStateDoesNotAllowAreRejected() throws Exception {
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");

        act(alice, maimai, "accept")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("You are not in this queue"));
        act(alice, maimai, "join");
        act(alice, maimai, "join")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("You are already in this queue"));
        act(alice, maimai, "done").andExpect(status().isConflict());
        act(alice, maimai, "accept");
        act(alice, maimai, "leave")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("You are playing: use done to end your play"));
        act(alice, maimai, "skip").andExpect(status().isConflict());
        act(alice, maimai, "accept").andExpect(status().isConflict());
    }

    @Test
    void anActivityWithSeveralSeatsOffersThemAtTheSameTime() throws Exception {
        long sdvx = activity("sdvx", 2, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        Cookie carol = player("carol");
        act(alice, sdvx, "join");
        act(bob, sdvx, "join");

        act(carol, sdvx, "join")
                .andExpect(jsonPath("$.offered[*].username", contains("alice", "bob")))
                .andExpect(jsonPath("$.waiting[*].username", contains("carol")));
    }

    @Test
    void aPlayerPlayingElsewhereIsOfferedTheSeatWithTheShorterDeadline() throws Exception {
        long chunithm = activity("chunithm", 1, 0);
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        act(alice, chunithm, "join");
        act(alice, chunithm, "accept");

        act(alice, maimai, "join").andExpect(jsonPath("$.offered[*].username", contains("alice")));

        Timestamp expiresAt = jdbcTemplate.queryForObject(
                "SELECT offer_expires_at FROM queue_entry WHERE activity_id = ?", Timestamp.class, maimai);
        assertThat(Duration.between(mutableClock.instant(), expiresAt.toInstant()))
                .isEqualTo(Duration.ofSeconds(30));
    }

    @Test
    void acceptingAnOfferMakesThePlayerEligibleForAFreeSeatTheyWereWaitingFor() throws Exception {
        long chunithm = activity("chunithm", 1, 0);
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        act(alice, chunithm, "join"); // offered chunithm
        act(alice, maimai, "join") // maimai is free, but alice already holds an offer: passed over
                .andExpect(jsonPath("$.offered", empty()))
                .andExpect(jsonPath("$.waiting[*].username", contains("alice")));

        act(alice, chunithm, "accept"); // alice now plays chunithm and holds no offer

        // Playing elsewhere makes her eligible again: maimai's free seat must be offered to her right away.
        mockMvc.perform(get(queuePath(maimai)).cookie(alice))
                .andExpect(jsonPath("$.offered[*].username", contains("alice")));
    }

    @Test
    void acceptingWhilePlayingElsewhereSwitchesActivityAndFreesTheSeat() throws Exception {
        long chunithm = activity("chunithm", 1, 30);
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, chunithm, "join");
        act(alice, chunithm, "accept");
        act(bob, chunithm, "join");
        mutableClock.advance(Duration.ofSeconds(45)); // alice has played 45 s on chunithm
        act(alice, maimai, "join"); // offered now, with the 30 s cross-activity deadline

        act(alice, maimai, "accept").andExpect(jsonPath("$.playing[*].username", contains("alice")));

        mockMvc.perform(get(queuePath(chunithm)).cookie(bob))
                .andExpect(jsonPath("$.playing", empty()))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")));
        assertThat(plays()).singleElement().satisfies(play -> {
            assertThat(play.get("end_reason")).isEqualTo("SWITCHED_ACTIVITY");
            assertThat(play.get("played_seconds")).isEqualTo(45L);
            assertThat(play.get("counted")).isEqualTo(true);
        });
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT count(*) FROM queue_entry WHERE status = 'PLAYING'", Integer.class))
                .isEqualTo(1);
    }

    @Test
    void anIgnoredCrossActivityOfferExpiresAfterThirtySecondsAndTheCurrentPlayGoesOn() throws Exception {
        long chunithm = activity("chunithm", 1, 0);
        long maimai = activity("maimai", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, chunithm, "join");
        act(alice, chunithm, "accept");
        act(alice, maimai, "join");
        act(bob, maimai, "join");

        mutableClock.advance(Duration.ofSeconds(29));
        assertThat(queueService.expireNextTurnOffer()).isFalse();
        mutableClock.advance(Duration.ofSeconds(1));
        assertThat(queueService.expireNextTurnOffer()).isTrue();

        mockMvc.perform(get(queuePath(maimai)).cookie(alice))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")))
                .andExpect(jsonPath("$.waiting[*].username", contains("alice")));
        mockMvc.perform(get(queuePath(chunithm)).cookie(alice))
                .andExpect(jsonPath("$.playing[*].username", contains("alice")));
    }

    @Test
    void switchingAnActivityOffEndsItsPlaysEmptiesItsQueueAndDropsItsOffers() throws Exception {
        long chunithm = activity("chunithm", 1, 0);
        long maimai = activity("maimai", 2, 30);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, maimai, "join");
        act(alice, maimai, "accept");
        act(bob, maimai, "join"); // offered the second seat
        act(bob, chunithm, "join"); // passed over: bob already holds an offer on maimai
        mutableClock.advance(Duration.ofSeconds(40));

        queueFacade.updateActivity(maimai, settings("maimai", 2, 30, false));

        assertThat(plays()).singleElement().satisfies(play -> {
            assertThat(play.get("end_reason")).isEqualTo("ACTIVITY_SWITCHED_OFF");
            assertThat(play.get("counted")).isEqualTo(true);
        });
        assertThat(jdbcTemplate.queryForObject(
                        "SELECT count(*) FROM queue_entry WHERE activity_id = ?", Integer.class, maimai))
                .isZero();
        mockMvc.perform(get(queuePath(maimai)).cookie(bob)).andExpect(status().isNotFound());
        mockMvc.perform(get(queuePath(chunithm)).cookie(bob))
                .andExpect(jsonPath("$.offered[*].username", contains("bob")));
    }

    @Test
    void loweringTheCapacityKeepsCurrentPlayersAndOnlyStopsNewOffers() throws Exception {
        long sdvx = activity("sdvx", 2, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        Cookie carol = player("carol");
        act(alice, sdvx, "join");
        act(bob, sdvx, "join");
        act(alice, sdvx, "accept");
        act(bob, sdvx, "accept");
        act(carol, sdvx, "join");

        queueFacade.updateActivity(sdvx, settings("sdvx", 1, 0, true));
        act(alice, sdvx, "done")
                .andExpect(jsonPath("$.playing[*].username", contains("bob")))
                .andExpect(jsonPath("$.offered", empty()));
        act(bob, sdvx, "done").andExpect(jsonPath("$.offered[*].username", contains("carol")));
    }

    @Test
    void raisingTheCapacityOffersTheNewSeatImmediately() throws Exception {
        long sdvx = activity("sdvx", 1, 0);
        Cookie alice = player("alice");
        Cookie bob = player("bob");
        act(alice, sdvx, "join");
        act(bob, sdvx, "join");

        queueFacade.updateActivity(sdvx, settings("sdvx", 2, 0, true));

        mockMvc.perform(get(queuePath(sdvx)).cookie(bob))
                .andExpect(jsonPath("$.offered[*].username", contains("alice", "bob")));
    }

    @Test
    void anActivityThatIsOffHasNoQueueAndAnonymousUsersAreRejected() throws Exception {
        long maimai = activity("maimai", 1, 0);
        queueFacade.updateActivity(maimai, settings("maimai", 1, 0, false));
        Cookie alice = player("alice");

        act(alice, maimai, "join").andExpect(status().isNotFound());
        mockMvc.perform(get(queuePath(maimai)).cookie(alice)).andExpect(status().isNotFound());
        mockMvc.perform(post(queuePath(maimai) + "/join")).andExpect(status().isUnauthorized());
    }

    private long activity(String name, int capacity, int minimumCycleSeconds) {
        return queueFacade
                .createActivity(settings(name, capacity, minimumCycleSeconds, true))
                .id();
    }

    private static Activity settings(String name, int capacity, int minimumCycleSeconds, boolean enabled) {
        return ActivityBuilder.builder()
                .name(name)
                .capacity(capacity)
                .minimumCycleSeconds(minimumCycleSeconds)
                .enabled(enabled)
                .build();
    }

    private Cookie player(String username) throws Exception {
        return registerPlayer(username, "player-password").getCookie("access_token");
    }

    private ResultActions act(Cookie player, long activityId, String action) throws Exception {
        return mockMvc.perform(post(queuePath(activityId) + "/" + action).cookie(player));
    }

    private static String queuePath(long activityId) {
        return "/api/activities/" + activityId + "/queue";
    }

    private List<Map<String, Object>> plays() {
        return jdbcTemplate.queryForList("SELECT played_seconds, counted, end_reason FROM queue_play");
    }
}
