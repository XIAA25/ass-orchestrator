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

    /** Players holding a turn offer or playing anywhere. They are passed over in other queues but keep their place. */
    static Set<Long> busyUserIds(List<QueueEntry> allEntries) {
        Set<Long> busyUserIds = new HashSet<>();
        for (QueueEntry entry : allEntries) {
            if (entry.status() != QueueEntryStatus.WAITING) {
                busyUserIds.add(entry.userId());
            }
        }
        return busyUserIds;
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
     * Offers every free seat of the given activities to the first waiting players who are not busy
     * elsewhere. A seat is taken by an OFFERED or PLAYING entry; if an activity has more taken seats than
     * its capacity (the admin lowered it), nobody is offered a seat until enough are free. Activities are
     * handled in the given order, so a player waiting on two free activities gets the earlier one.
     *
     * @return the entries that became OFFERED
     */
    static List<QueueEntry> offerFreeSeats(
            List<Activity> enabledActivities, List<QueueEntry> allEntries, Instant offerExpiresAt) {
        Set<Long> busyUserIds = busyUserIds(allEntries);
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
                if (busyUserIds.contains(waiting.userId())) {
                    continue;
                }
                offers.add(QueueEntryBuilder.builder(waiting)
                        .status(QueueEntryStatus.OFFERED)
                        .offerExpiresAt(offerExpiresAt)
                        .build());
                busyUserIds.add(waiting.userId());
                freeSeats--;
            }
        }
        return offers;
    }

    /**
     * Skipping a turn offer (or letting it expire): the player goes back in line right behind the next
     * waiting player who can play, with their skip counter increased. If nobody else can play, the player
     * leaves the queue instead.
     */
    static SkipOutcome skip(QueueEntry skipper, List<QueueEntry> activityEntries, Set<Long> busyUserIds) {
        List<QueueEntry> waiting = waitingInOrder(activityEntries);
        int nextAvailable = -1;
        for (int index = 0; index < waiting.size(); index++) {
            if (!busyUserIds.contains(waiting.get(index).userId())) {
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
