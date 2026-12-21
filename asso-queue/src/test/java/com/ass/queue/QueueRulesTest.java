package com.ass.queue;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class QueueRulesTest {

    private static final Instant EXPIRES = Instant.parse("2026-12-21T20:02:00Z");
    private static final Instant CROSS_ACTIVITY_EXPIRES = Instant.parse("2026-12-21T20:00:30Z");
    private static final Activity MAIMAI = activity(1L, 1);
    private static final Activity CHUNITHM = activity(2L, 1);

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
    void joiningGoesToTheBackOfTheQueue() {
        assertThat(QueueRules.nextWaitingPosition(List.of())).isEqualTo(1);
        assertThat(QueueRules.nextWaitingPosition(List.of(waiting(10L, 1L, 100L, 4), offered(11L, 1L, 101L))))
                .isEqualTo(5);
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
