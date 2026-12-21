package com.ass.queue;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.FairnessCreditBuilder;
import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QueueRulesTest {

    private static final Instant EXPIRES = Instant.parse("2026-12-21T20:02:00Z");
    private static final Instant CROSS_ACTIVITY_EXPIRES = Instant.parse("2026-12-21T20:00:30Z");
    private static final Activity MAIMAI = activity(1L, 1);
    private static final Activity CHUNITHM = activity(2L, 1);
    private static final int MAX_CATCH_UP = 2;

    @Test
    void aFreeSeatGoesToTheFirstWaitingPlayer() {
        List<QueueEntry> entries = List.of(waiting(11L, 1L, 101L, 2), waiting(10L, 1L, 100L, 1));

        List<QueueEntry> offers = QueueRules.offerFreeSeats(List.of(MAIMAI), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES);

        assertThat(offers).singleElement().satisfies(offer -> {
            assertThat(offer.userId()).isEqualTo(100L);
            assertThat(offer.status()).isEqualTo(QueueEntryStatus.OFFERED);
            assertThat(offer.offerExpiresAt()).isEqualTo(EXPIRES);
        });
    }

    @Test
    void noSeatIsOfferedWhenAllAreTaken() {
        List<QueueEntry> entries = List.of(playing(10L, 1L, 100L), waiting(11L, 1L, 101L, 1));

        assertThat(QueueRules.offerFreeSeats(List.of(MAIMAI), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES))
                .isEmpty();
    }

    @Test
    void anActivityWithSeveralSeatsOffersEachFreeSeat() {
        Activity twoSeats = activity(1L, 3);
        List<QueueEntry> entries = List.of(
                playing(10L, 1L, 100L),
                waiting(11L, 1L, 101L, 1),
                waiting(12L, 1L, 102L, 2),
                waiting(13L, 1L, 103L, 3));

        assertThat(QueueRules.offerFreeSeats(List.of(twoSeats), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES))
                .extracting(QueueEntry::userId)
                .containsExactly(101L, 102L);
    }

    @Test
    void aLoweredCapacityOffersNothingUntilEnoughSeatsAreFree() {
        Activity loweredToOne = activity(1L, 1);
        List<QueueEntry> entries = List.of(playing(10L, 1L, 100L), playing(11L, 1L, 101L), waiting(12L, 1L, 102L, 1));

        assertThat(QueueRules.offerFreeSeats(List.of(loweredToOne), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES))
                .isEmpty();
    }

    @Test
    void aPlayerPlayingElsewhereIsOfferedTheSeatWithTheShorterDeadline() {
        List<QueueEntry> entries = List.of(
                playing(20L, 2L, 100L), // 100 plays chunithm
                waiting(10L, 1L, 100L, 1),
                waiting(11L, 1L, 101L, 2));

        List<QueueEntry> offers =
                QueueRules.offerFreeSeats(List.of(MAIMAI, CHUNITHM), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES);

        assertThat(offers).singleElement().satisfies(offer -> {
            assertThat(offer.userId()).isEqualTo(100L);
            assertThat(offer.offerExpiresAt()).isEqualTo(CROSS_ACTIVITY_EXPIRES);
        });
    }

    @Test
    void aPlayerHoldingAnOfferElsewhereIsPassedOverButKeepsTheirPlace() {
        List<QueueEntry> entries = List.of(
                offered(20L, 2L, 100L), // 100 holds an offer on chunithm
                waiting(10L, 1L, 100L, 1),
                waiting(11L, 1L, 101L, 2));

        List<QueueEntry> offers =
                QueueRules.offerFreeSeats(List.of(MAIMAI, CHUNITHM), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES);

        assertThat(offers).extracting(QueueEntry::userId).containsExactly(101L);
        assertThat(QueueRules.waitingInOrder(QueueRules.entriesOf(1L, entries))
                        .getFirst()
                        .userId())
                .isEqualTo(100L);
    }

    @Test
    void aPlayerWaitingOnTwoFreeActivitiesIsOfferedOnlyOne() {
        List<QueueEntry> entries = List.of(waiting(10L, 1L, 100L, 1), waiting(20L, 2L, 100L, 1));

        assertThat(QueueRules.offerFreeSeats(List.of(MAIMAI, CHUNITHM), entries, EXPIRES, CROSS_ACTIVITY_EXPIRES))
                .singleElement()
                .extracting(QueueEntry::activityId)
                .isEqualTo(1L);
    }

    @Test
    void skipPlacesThePlayerRightBehindTheNextWaitingPlayerAndCountsTheSkip() {
        QueueEntry skipper = offered(10L, 1L, 100L);
        List<QueueEntry> activityEntries =
                List.of(skipper, waiting(11L, 1L, 101L, 1), waiting(12L, 1L, 102L, 2), waiting(13L, 1L, 103L, 3));

        QueueRules.SkipOutcome outcome = QueueRules.skip(skipper, activityEntries, Set.of(100L));

        assertThat(outcome.leavesQueue()).isFalse();
        assertThat(outcome.waitingToSave()).extracting(QueueEntry::userId).containsExactly(101L, 100L, 102L, 103L);
        assertThat(outcome.waitingToSave()).extracting(QueueEntry::position).containsExactly(1, 2, 3, 4);
        QueueEntry skipped = outcome.waitingToSave().get(1);
        assertThat(skipped.status()).isEqualTo(QueueEntryStatus.WAITING);
        assertThat(skipped.skipCount()).isEqualTo(1);
        assertThat(skipped.offerExpiresAt()).isNull();
    }

    @Test
    void skipGoesBehindTheNextPlayerWhoCanTakeTheSeatNotBehindOneHoldingAnOffer() {
        QueueEntry skipper = offered(10L, 1L, 100L);
        List<QueueEntry> activityEntries = List.of(skipper, waiting(11L, 1L, 101L, 1), waiting(12L, 1L, 102L, 2));

        // 101 holds an offer on another activity: 102 is the next player who can take the seat.
        QueueRules.SkipOutcome outcome = QueueRules.skip(skipper, activityEntries, Set.of(100L, 101L));

        assertThat(outcome.waitingToSave()).extracting(QueueEntry::userId).containsExactly(101L, 102L, 100L);
    }

    @Test
    void skipWithNobodyElseWhoCanTakeTheSeatLeavesTheQueue() {
        QueueEntry skipper = offered(10L, 1L, 100L);

        assertThat(QueueRules.skip(skipper, List.of(skipper), Set.of(100L)).leavesQueue())
                .isTrue();
        assertThat(QueueRules.skip(skipper, List.of(skipper, waiting(11L, 1L, 101L, 1)), Set.of(100L, 101L))
                        .leavesQueue())
                .isTrue();
    }

    @Test
    void joiningAnEmptyQueueTakesTheFirstPlace() {
        QueueRules.Placement placement = QueueRules.placeJoiningPlayer(1L, 100L, List.of(), Map.of(), MAX_CATCH_UP);

        assertThat(placement.forgivenCyclesAdded()).isZero();
        assertThat(placement.caughtUp()).isFalse();
        assertThat(placement.waitingToSave()).singleElement().satisfies(joined -> {
            assertThat(joined.id()).isNull();
            assertThat(joined.userId()).isEqualTo(100L);
            assertThat(joined.status()).isEqualTo(QueueEntryStatus.WAITING);
            assertThat(joined.position()).isEqualTo(1);
        });
    }

    @Test
    void joiningWithTheSameCountAsEveryoneGoesToTheBackLikeFirstInFirstOut() {
        List<QueueEntry> entries =
                List.of(playing(10L, 1L, 100L), waiting(11L, 1L, 101L, 1), waiting(12L, 1L, 102L, 2));

        QueueRules.Placement placement = QueueRules.placeJoiningPlayer(
                1L, 103L, entries, Map.of(100L, 3, 101L, 3, 102L, 3, 103L, 3), MAX_CATCH_UP);

        assertThat(placement.caughtUp()).isFalse();
        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(101L, 102L, 103L);
        assertThat(placement.waitingToSave()).extracting(QueueEntry::position).containsExactly(1, 2, 3);
    }

    @Test
    void referenceScenarioThePlayerWhoStepsAwayGoesInFrontWithoutForgiveness() {
        // A (100) plays, B (101) and D (103) wait, all with 5 cycles. C (102) comes back with 3: 2 behind.
        List<QueueEntry> entries =
                List.of(playing(10L, 1L, 100L), waiting(11L, 1L, 101L, 1), waiting(13L, 1L, 103L, 2));

        QueueRules.Placement placement =
                QueueRules.placeJoiningPlayer(1L, 102L, entries, Map.of(100L, 5, 101L, 5, 102L, 3, 103L, 5), 2);

        assertThat(placement.forgivenCyclesAdded()).isZero();
        assertThat(placement.caughtUp()).isTrue();
        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(102L, 101L, 103L);
    }

    @Test
    void aLateArrivalHasCyclesForgivenUpToTheMaximumCatchUpBelowThePace() {
        List<QueueEntry> entries = List.of(playing(10L, 1L, 100L), waiting(11L, 1L, 101L, 1));

        QueueRules.Placement placement =
                QueueRules.placeJoiningPlayer(1L, 102L, entries, Map.of(100L, 10, 101L, 10), 2);

        assertThat(placement.forgivenCyclesAdded()).isEqualTo(8);
        assertThat(placement.caughtUp()).isTrue();
        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(102L, 101L);
    }

    @Test
    void playersWhoLeftTheActivityStillSetThePace() {
        // A (100) and B (101) reached 10 and left. Only C (102, 5 cycles) waits; E (103) joins with 0.
        List<QueueEntry> entries = List.of(playing(12L, 1L, 104L), waiting(11L, 1L, 102L, 1));

        QueueRules.Placement placement =
                QueueRules.placeJoiningPlayer(1L, 103L, entries, Map.of(100L, 10, 101L, 10, 102L, 5, 104L, 9), 2);

        // Counted as 8, against the pace of 10: behind C (5), who arrived first.
        assertThat(placement.forgivenCyclesAdded()).isEqualTo(8);
        assertThat(placement.caughtUp()).isFalse();
        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(102L, 103L);
    }

    @Test
    void friendsArrivingTogetherAreForgivenAlikeAndKeepTheirOrderOfArrival() {
        // Regulars at 10. N1 (102) already joined and was forgiven 8 (count 8); N2 (103) joins with 0.
        List<QueueEntry> entries =
                List.of(playing(10L, 1L, 100L), waiting(12L, 1L, 102L, 1), waiting(11L, 1L, 101L, 2));

        QueueRules.Placement placement =
                QueueRules.placeJoiningPlayer(1L, 103L, entries, Map.of(100L, 10, 101L, 10, 102L, 8), 2);

        assertThat(placement.forgivenCyclesAdded()).isEqualTo(8);
        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(102L, 103L, 101L);
    }

    @Test
    void theFirstPlayerOfTheSessionHasNothingForgiven() {
        QueueRules.Placement placement = QueueRules.placeJoiningPlayer(1L, 100L, List.of(), Map.of(), 2);

        assertThat(placement.forgivenCyclesAdded()).isZero();
    }

    @Test
    void thePlayerSettingThePaceHasNothingForgiven() {
        QueueRules.Placement placement = QueueRules.placeJoiningPlayer(
                1L, 100L, List.of(waiting(11L, 1L, 101L, 1)), Map.of(100L, 12, 101L, 3), 2);

        assertThat(placement.forgivenCyclesAdded()).isZero();
        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(101L, 100L);
    }

    @Test
    void aPlayerWhoKeepsLeavingGoesInFrontEachTimeTheyComeBackBehind() {
        // C (102) comes back three times; A (100) plays and B (101) waits, both with the same count.
        // Counts are cycles + forgiven: after each return C plays once more and leaves again.
        record Return(int othersCount, int countOfC, int expectedForgiven) {}
        for (Return comeBack : List.of(new Return(3, 1, 0), new Return(6, 2, 2), new Return(9, 5, 2))) {
            List<QueueEntry> entries = List.of(playing(10L, 1L, 100L), waiting(11L, 1L, 101L, 1));

            QueueRules.Placement placement = QueueRules.placeJoiningPlayer(
                    1L,
                    102L,
                    entries,
                    Map.of(100L, comeBack.othersCount(), 101L, comeBack.othersCount(), 102L, comeBack.countOfC()),
                    2);

            assertThat(placement.forgivenCyclesAdded()).isEqualTo(comeBack.expectedForgiven());
            assertThat(placement.caughtUp()).isTrue();
            assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(102L, 101L);
        }
    }

    @Test
    void aJoiningPlayerNeverGoesInFrontOfAPrioritizedPlayer() {
        List<QueueEntry> entries = List.of(prioritized(waiting(11L, 1L, 101L, 1)), waiting(12L, 1L, 102L, 2));

        QueueRules.Placement placement =
                QueueRules.placeJoiningPlayer(1L, 103L, entries, Map.of(101L, 9, 102L, 9, 103L, 8), 2);

        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(101L, 103L, 102L);
    }

    @Test
    void aJoiningPlayerGoesInFrontOfTheFirstWaitingPlayerWithAHigherCount() {
        // After a skip, 102 (3 cycles) waits behind 101 (9): the joiner with 5 goes in front of 101.
        List<QueueEntry> entries = List.of(waiting(11L, 1L, 101L, 1), waiting(12L, 1L, 102L, 2));

        QueueRules.Placement placement =
                QueueRules.placeJoiningPlayer(1L, 103L, entries, Map.of(101L, 9, 102L, 3, 103L, 5), 2);

        assertThat(placement.waitingToSave()).extracting(QueueEntry::userId).containsExactly(103L, 101L, 102L);
    }

    @Test
    void fairnessCountsAddForgivenCyclesToCycles() {
        Map<Long, Integer> counts = QueueRules.fairnessCounts(
                Map.of(100L, 4, 101L, 7),
                Map.of(
                        100L,
                                FairnessCreditBuilder.builder()
                                        .userId(100L)
                                        .forgivenCycles(3)
                                        .build(),
                        102L,
                                FairnessCreditBuilder.builder()
                                        .userId(102L)
                                        .forgivenCycles(2)
                                        .build()));

        assertThat(counts).containsExactlyInAnyOrderEntriesOf(Map.of(100L, 7, 101L, 7, 102L, 2));
    }

    @Test
    void prioritizingMovesAWaitingPlayerToTheFrontBehindPlayersAlreadyPrioritized() {
        QueueEntry target = waiting(13L, 1L, 103L, 3);
        List<QueueEntry> entries = List.of(
                prioritized(waiting(11L, 1L, 101L, 1)), waiting(12L, 1L, 102L, 2), target, playing(10L, 1L, 100L));

        List<QueueEntry> reordered = QueueRules.prioritize(target, entries);

        assertThat(reordered).extracting(QueueEntry::userId).containsExactly(101L, 103L, 102L);
        assertThat(reordered).extracting(QueueEntry::position).containsExactly(1, 2, 3);
        assertThat(reordered).extracting(QueueEntry::prioritized).containsExactly(true, true, false);
    }

    @Test
    void skippingDropsAnAdminPriority() {
        QueueEntry skipper = prioritized(offered(10L, 1L, 100L));

        QueueRules.SkipOutcome outcome =
                QueueRules.skip(skipper, List.of(skipper, waiting(11L, 1L, 101L, 1)), Set.of(100L));

        assertThat(outcome.waitingToSave()).extracting(QueueEntry::prioritized).containsExactly(false, false);
    }

    @Test
    void nobodyWaitingIgnoresPlayersWhoPlayOrHoldAnOffer() {
        assertThat(QueueRules.nobodyWaiting(List.of(playing(10L, 1L, 100L), offered(11L, 1L, 101L))))
                .isTrue();
        assertThat(QueueRules.nobodyWaiting(List.of(playing(10L, 1L, 100L), waiting(11L, 1L, 101L, 1))))
                .isFalse();
    }

    @Test
    void aPlayCountsOnlyFromTheMinimumCycleTime() {
        assertThat(QueueRules.countsAsCycle(29, 30)).isFalse();
        assertThat(QueueRules.countsAsCycle(30, 30)).isTrue();
        assertThat(QueueRules.countsAsCycle(0, 0)).isTrue();
    }

    private static Activity activity(long id, int capacity) {
        return ActivityBuilder.builder()
                .id(id)
                .name("activity-" + id)
                .capacity(capacity)
                .enabled(true)
                .build();
    }

    private static QueueEntry prioritized(QueueEntry entry) {
        return QueueEntryBuilder.builder(entry).prioritized(true).build();
    }

    private static QueueEntry waiting(long id, long activityId, long userId, int position) {
        return entry(id, activityId, userId, QueueEntryStatus.WAITING, position);
    }

    private static QueueEntry offered(long id, long activityId, long userId) {
        return QueueEntryBuilder.builder(entry(id, activityId, userId, QueueEntryStatus.OFFERED, 0))
                .offerExpiresAt(EXPIRES)
                .build();
    }

    private static QueueEntry playing(long id, long activityId, long userId) {
        return QueueEntryBuilder.builder(entry(id, activityId, userId, QueueEntryStatus.PLAYING, 0))
                .playStartedAt(EXPIRES.minusSeconds(600))
                .build();
    }

    private static QueueEntry entry(long id, long activityId, long userId, QueueEntryStatus status, int position) {
        return QueueEntryBuilder.builder()
                .id(id)
                .activityId(activityId)
                .userId(userId)
                .status(status)
                .position(position)
                .build();
    }
}
