package com.ass.queue;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.FairnessCredit;
import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The queue rules as pure functions over entries already loaded from the database. No I/O and no clock: the
 * caller passes everything in, under the queue lock, and saves what comes back.
 *
 * <p>The waiting order is stored (positions). Fairness decides where a player is placed when they join
 * ({@link #placeJoiningPlayer}); skips and the admin's priority move players afterwards.
 */
final class QueueRules {

    private static final Comparator<QueueEntry> QUEUE_ORDER = Comparator.comparingInt(QueueEntry::position)
            .thenComparing(QueueEntry::id, Comparator.nullsLast(Comparator.naturalOrder()));

    private QueueRules() {}

    /**
     * Players holding a turn offer anywhere. A player holds at most one offer at a time, so they are passed
     * over in other queues (keeping their place) until that offer is accepted, skipped or expired.
     */
    static Set<Long> usersHoldingAnOffer(List<QueueEntry> allEntries) {
        return usersWithStatus(allEntries, QueueEntryStatus.OFFERED);
    }

    /** Players playing anywhere. They can still be offered a seat elsewhere: accepting it switches activity. */
    static Set<Long> usersPlaying(List<QueueEntry> allEntries) {
        return usersWithStatus(allEntries, QueueEntryStatus.PLAYING);
    }

    private static Set<Long> usersWithStatus(List<QueueEntry> allEntries, QueueEntryStatus status) {
        Set<Long> userIds = new HashSet<>();
        for (QueueEntry entry : allEntries) {
            if (entry.status() == status) {
                userIds.add(entry.userId());
            }
        }
        return userIds;
    }

    static List<QueueEntry> entriesOf(long activityId, List<QueueEntry> allEntries) {
        return allEntries.stream()
                .filter(entry -> entry.activityId() == activityId)
                .toList();
    }

    static List<QueueEntry> waitingInOrder(List<QueueEntry> activityEntries) {
        return activityEntries.stream()
                .filter(entry -> entry.status() == QueueEntryStatus.WAITING)
                .sorted(QUEUE_ORDER)
                .toList();
    }

    /**
     * Places a player joining the activity's queue (fair queue). A player's fairness count is their cycles on
     * this activity this session plus their forgiven cycles.
     *
     * <ol>
     *   <li>The activity's <em>pace</em> is the highest fairness count any player reached on it this session,
     *       whether or not they are on it now. If the player's count is more than {@code maxCatchUpCycles} below
     *       the pace, cycles are forgiven to bring it to exactly {@code maxCatchUpCycles} below. So a catch-up
     *       lasts at most that many extra turns, and how much is forgiven depends only on the session so far,
     *       not on who happens to be at the activity when the player joins.
     *   <li>The player goes in front of the first waiting player with a higher count, but never in front of a
     *       player the admin prioritized. With an equal count they go behind, as in a first-in, first-out queue.
     * </ol>
     *
     * @param fairnessCounts every fairness count on this activity this session, by user id, including players who
     *     are not in its queue now; users without one have 0
     */
    static Placement placeJoiningPlayer(
            long activityId,
            long userId,
            List<QueueEntry> activityEntries,
            Map<Long, Integer> fairnessCounts,
            int maxCatchUpCycles) {
        int count = fairnessCounts.getOrDefault(userId, 0);
        int pace = fairnessCounts.values().stream()
                .mapToInt(Integer::intValue)
                .max()
                .orElse(0);
        int forgivenCyclesAdded = Math.max(0, pace - maxCatchUpCycles - count);
        int placedCount = count + forgivenCyclesAdded;

        List<QueueEntry> waiting = waitingInOrder(activityEntries);
        int index = firstPlaceAfterPrioritized(waiting);
        while (index < waiting.size()
                && fairnessCounts.getOrDefault(waiting.get(index).userId(), 0) <= placedCount) {
            index++;
        }
        boolean caughtUp = index < waiting.size();
        List<QueueEntry> reordered = new ArrayList<>(waiting);
        reordered.add(
                index,
                QueueEntryBuilder.builder()
                        .activityId(activityId)
                        .userId(userId)
                        .status(QueueEntryStatus.WAITING)
                        .build());
        return new Placement(forgivenCyclesAdded, caughtUp, renumbered(reordered));
    }

    /**
     * Admin priority: the waiting player moves to the front of the waiting order, behind players already
     * prioritized, and is marked prioritized.
     *
     * @return every waiting entry of the activity with its new position
     */
    static List<QueueEntry> prioritize(QueueEntry waitingEntry, List<QueueEntry> activityEntries) {
        List<QueueEntry> others = waitingInOrder(activityEntries).stream()
                .filter(entry -> !entry.id().equals(waitingEntry.id()))
                .toList();
        int index = firstPlaceAfterPrioritized(others);
        List<QueueEntry> reordered = new ArrayList<>(others);
        reordered.add(
                index, QueueEntryBuilder.builder(waitingEntry).prioritized(true).build());
        return renumbered(reordered);
    }

    /**
     * Each player's fairness count on one activity in one session: cycles plus forgiven cycles, by user id.
     * Players with neither are absent (their count is 0).
     */
    static Map<Long, Integer> fairnessCounts(Map<Long, Integer> cycles, Map<Long, FairnessCredit> credits) {
        Map<Long, Integer> counts = new HashMap<>(cycles);
        for (FairnessCredit credit : credits.values()) {
            counts.merge(credit.userId(), credit.forgivenCycles(), Integer::sum);
        }
        return counts;
    }

    // The place right behind the last prioritized waiting player (0 when there is none).
    private static int firstPlaceAfterPrioritized(List<QueueEntry> waiting) {
        int place = 0;
        for (int index = 0; index < waiting.size(); index++) {
            if (waiting.get(index).prioritized()) {
                place = index + 1;
            }
        }
        return place;
    }

    private static List<QueueEntry> renumbered(List<QueueEntry> waitingInNewOrder) {
        List<QueueEntry> renumbered = new ArrayList<>();
        for (int index = 0; index < waitingInNewOrder.size(); index++) {
            renumbered.add(QueueEntryBuilder.builder(waitingInNewOrder.get(index))
                    .position(index + 1)
                    .build());
        }
        return renumbered;
    }

    /**
     * Offers every free seat of the given activities to the first waiting players who do not already hold
     * an offer. A seat is taken by an OFFERED or PLAYING entry; if an activity has more taken seats than its
     * capacity (the admin lowered it), nobody is offered a seat until enough are free. Activities are
     * handled in the given order, so a player waiting on two free activities gets the earlier one.
     *
     * <p>A player who is playing on another activity is offered the seat too, with the shorter
     * cross-activity deadline: accepting it ends their current play.
     *
     * @return the entries that became OFFERED
     */
    static List<QueueEntry> offerFreeSeats(
            List<Activity> enabledActivities,
            List<QueueEntry> allEntries,
            Instant offerExpiresAt,
            Instant crossActivityOfferExpiresAt) {
        Set<Long> usersHoldingAnOffer = usersHoldingAnOffer(allEntries);
        Set<Long> usersPlaying = usersPlaying(allEntries);
        List<QueueEntry> offers = new ArrayList<>();
        for (Activity activity : enabledActivities) {
            List<QueueEntry> activityEntries = entriesOf(activity.id(), allEntries);
            long takenSeats = activityEntries.stream()
                    .filter(entry -> entry.status() != QueueEntryStatus.WAITING)
                    .count();
            long freeSeats = activity.capacity() - takenSeats;
            for (QueueEntry waiting : waitingInOrder(activityEntries)) {
                if (freeSeats <= 0) {
                    break;
                }
                if (usersHoldingAnOffer.contains(waiting.userId())) {
                    continue;
                }
                offers.add(QueueEntryBuilder.builder(waiting)
                        .status(QueueEntryStatus.OFFERED)
                        .offerExpiresAt(
                                usersPlaying.contains(waiting.userId()) ? crossActivityOfferExpiresAt : offerExpiresAt)
                        .build());
                usersHoldingAnOffer.add(waiting.userId());
                freeSeats--;
            }
        }
        return offers;
    }

    /**
     * Skipping a turn offer (or letting it expire): the player goes back in line right behind the next
     * waiting player who can be offered the seat (one who does not hold an offer elsewhere), with their
     * skip counter increased and an admin priority dropped (it was for that turn). If nobody else can be
     * offered it, the player leaves the queue instead.
     */
    static SkipOutcome skip(QueueEntry skipper, List<QueueEntry> activityEntries, Set<Long> usersHoldingAnOffer) {
        List<QueueEntry> waiting = waitingInOrder(activityEntries);
        int nextAvailable = -1;
        for (int index = 0; index < waiting.size(); index++) {
            if (!usersHoldingAnOffer.contains(waiting.get(index).userId())) {
                nextAvailable = index;
                break;
            }
        }
        if (nextAvailable < 0) {
            return new SkipOutcome(true, List.of());
        }
        List<QueueEntry> reordered = new ArrayList<>(waiting);
        reordered.add(
                nextAvailable + 1,
                QueueEntryBuilder.builder(skipper)
                        .status(QueueEntryStatus.WAITING)
                        .skipCount(skipper.skipCount() + 1)
                        .prioritized(false)
                        .offerExpiresAt(null)
                        .build());
        return new SkipOutcome(false, renumbered(reordered));
    }

    /**
     * Whether nobody is waiting for the activity. A player leaving such an activity (done, or switching
     * away) gets a courtesy cooldown on it, so others get a chance to join first.
     */
    static boolean nobodyWaiting(List<QueueEntry> activityEntries) {
        return waitingInOrder(activityEntries).isEmpty();
    }

    /** A play counts as a cycle (and its time counts) only if it lasted at least the minimum cycle time. */
    static boolean countsAsCycle(long playedSeconds, int minimumCycleSeconds) {
        return playedSeconds >= minimumCycleSeconds;
    }

    /**
     * @param forgivenCyclesAdded cycles to add to the joining player's forgiven cycles (0 when none)
     * @param caughtUp the player was placed in front of at least one waiting player: one more catch-up
     * @param waitingToSave every waiting entry of the activity with its new position, the new one (no id) included
     */
    record Placement(int forgivenCyclesAdded, boolean caughtUp, List<QueueEntry> waitingToSave) {}

    /**
     * @param leavesQueue the skipper leaves the queue because nobody else can play
     * @param waitingToSave otherwise, every waiting entry of the activity with its new position, skipper included
     */
    record SkipOutcome(boolean leavesQueue, List<QueueEntry> waitingToSave) {}
}
