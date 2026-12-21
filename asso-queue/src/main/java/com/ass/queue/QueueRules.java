package com.ass.queue;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The queue rules (FIFO for now) as pure functions over entries already loaded from the database. No I/O
 * and no clock: the caller passes everything in, under the queue lock, and saves what comes back. The
 * fairness algorithm will later replace the ordering part of these rules.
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

    /** Position for a player joining at the back of the queue. */
    static int nextWaitingPosition(List<QueueEntry> activityEntries) {
        return waitingInOrder(activityEntries).stream()
                        .mapToInt(QueueEntry::position)
                        .max()
                        .orElse(0)
                + 1;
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
     * skip counter increased. If nobody else can be offered it, the player leaves the queue instead.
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
                        .offerExpiresAt(null)
                        .build());
        List<QueueEntry> renumbered = new ArrayList<>();
        for (int index = 0; index < reordered.size(); index++) {
            renumbered.add(QueueEntryBuilder.builder(reordered.get(index))
                    .position(index + 1)
                    .build());
        }
        return new SkipOutcome(false, renumbered);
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
     * @param leavesQueue the skipper leaves the queue because nobody else can play
     * @param waitingToSave otherwise, every waiting entry of the activity with its new position, skipper included
     */
    record SkipOutcome(boolean leavesQueue, List<QueueEntry> waitingToSave) {}
}
