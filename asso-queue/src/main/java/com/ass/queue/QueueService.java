package com.ass.queue;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityOverview;
import com.ass.domain.queue.ActivityOverviewBuilder;
import com.ass.domain.queue.ActivityQueue;
import com.ass.domain.queue.ActivityQueueBuilder;
import com.ass.domain.queue.Play;
import com.ass.domain.queue.PlayBuilder;
import com.ass.domain.queue.PlayEndReason;
import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import com.ass.domain.queue.QueuePlayer;
import com.ass.domain.queue.QueuePlayerBuilder;
import com.ass.domain.user.User;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.exceptions.QueueActionNotAllowedException;
import com.ass.genericrepositories.ActivityCoreRepository;
import com.ass.genericrepositories.PlayCoreRepository;
import com.ass.genericrepositories.QueueEntryCoreRepository;
import com.ass.services.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Queue actions. Every method that changes queue state is one transaction whose first database call is
 * {@link QueueEntryCoreRepository#lockAllQueues()}: all queue changes run one after another, and each one
 * reads state that the previous one fully committed (ADR-007). The rules themselves live in
 * {@link QueueRules}.
 */
@Service
public class QueueService {

    @Autowired
    private QueueEntryCoreRepository queueEntryCoreRepository;

    @Autowired
    private PlayCoreRepository playCoreRepository;

    @Autowired
    private ActivityCoreRepository activityCoreRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private Clock clock;

    // How long a player has to accept a turn offer. Becomes an admin setting when settings exist.
    @Value("${ass.queue.turn-offer-timeout:120s}")
    private Duration turnOfferTimeout;

    // Shorter, for a player who is playing on another activity: they are standing at that activity, and
    // the others waiting should not lose two minutes if they ignore the offer.
    @Value("${ass.queue.cross-activity-turn-offer-timeout:30s}")
    private Duration crossActivityTurnOfferTimeout;

    @Transactional(readOnly = true)
    public List<ActivityOverview> listEnabledActivities() {
        Map<Long, Integer> playingCounts = queueEntryCoreRepository.countPlayingByActivity();
        return activityCoreRepository.findAllEnabled().stream()
                .map(activity -> ActivityOverviewBuilder.builder()
                        .activity(activity)
                        .playingCount(playingCounts.getOrDefault(activity.id(), 0))
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
    public ActivityQueue getQueue(long activityId) {
        return view(enabledActivity(activityId).id());
    }

    @Transactional
    public ActivityQueue join(long activityId, long userId) {
        queueEntryCoreRepository.lockAllQueues();
        enabledActivity(activityId);
        List<QueueEntry> activityEntries = queueEntryCoreRepository.findByActivityId(activityId);
        if (activityEntries.stream().anyMatch(entry -> entry.userId() == userId)) {
            throw new QueueActionNotAllowedException("You are already in this queue");
        }
        queueEntryCoreRepository.saveAll(List.of(QueueEntryBuilder.builder()
                .activityId(activityId)
                .userId(userId)
                .status(QueueEntryStatus.WAITING)
                .position(QueueRules.nextWaitingPosition(activityEntries))
                .build()));
        offerFreeSeats();
        return view(activityId);
    }

    @Transactional
    public ActivityQueue leave(long activityId, long userId) {
        queueEntryCoreRepository.lockAllQueues();
        enabledActivity(activityId);
        QueueEntry entry = entryOf(activityId, userId);
        if (entry.status() == QueueEntryStatus.PLAYING) {
            throw new QueueActionNotAllowedException("You are playing: use done to end your play");
        }
        queueEntryCoreRepository.deleteAll(List.of(entry));
        offerFreeSeats();
        return view(activityId);
    }

    @Transactional
    public ActivityQueue accept(long activityId, long userId) {
        queueEntryCoreRepository.lockAllQueues();
        enabledActivity(activityId);
        QueueEntry entry = entryOf(activityId, userId);
        if (entry.status() != QueueEntryStatus.OFFERED) {
            throw new QueueActionNotAllowedException("You have no turn offer to accept");
        }
        Instant now = clock.instant();
        if (!now.isBefore(entry.offerExpiresAt())) {
            // The expiry task will process it as a skip, like any other expired offer.
            throw new QueueActionNotAllowedException("Your turn offer has expired");
        }
        // Accepting while playing elsewhere switches activity: that play ends here, in the same transaction,
        // so a player never plays on two activities.
        Optional<QueueEntry> playingElsewhere = queueEntryCoreRepository.findAll().stream()
                .filter(other -> other.userId() == userId && other.status() == QueueEntryStatus.PLAYING)
                .findFirst();
        if (playingElsewhere.isPresent()) {
            QueueEntry previous = playingElsewhere.orElseThrow();
            Activity previousActivity = activityCoreRepository
                    .findById(previous.activityId())
                    .orElseThrow(() -> new ActivityNotFoundException(previous.activityId()));
            playCoreRepository.saveAll(
                    List.of(endPlay(previous, previousActivity, PlayEndReason.SWITCHED_ACTIVITY, now)));
            queueEntryCoreRepository.deleteAll(List.of(previous));
        }
        queueEntryCoreRepository.saveAll(List.of(QueueEntryBuilder.builder(entry)
                .status(QueueEntryStatus.PLAYING)
                .playStartedAt(now)
                .offerExpiresAt(null)
                .skipCount(0)
                .build()));
        if (playingElsewhere.isPresent()) {
            offerFreeSeats(); // the seat freed on the previous activity
        }
        return view(activityId);
    }

    @Transactional
    public ActivityQueue skip(long activityId, long userId) {
        queueEntryCoreRepository.lockAllQueues();
        enabledActivity(activityId);
        QueueEntry entry = entryOf(activityId, userId);
        if (entry.status() != QueueEntryStatus.OFFERED) {
            throw new QueueActionNotAllowedException("You have no turn offer to skip");
        }
        skipOffer(entry);
        return view(activityId);
    }

    @Transactional
    public ActivityQueue done(long activityId, long userId) {
        queueEntryCoreRepository.lockAllQueues();
        Activity activity = enabledActivity(activityId);
        QueueEntry entry = entryOf(activityId, userId);
        if (entry.status() != QueueEntryStatus.PLAYING) {
            throw new QueueActionNotAllowedException("You are not playing");
        }
        playCoreRepository.saveAll(List.of(endPlay(entry, activity, PlayEndReason.DONE, clock.instant())));
        queueEntryCoreRepository.deleteAll(List.of(entry));
        offerFreeSeats();
        return view(activityId);
    }

    /**
     * Handles the turn offer that expired first, exactly like a skip. One expiry per transaction keeps it
     * identical to a player's own skip.
     *
     * @return false when no offer has expired
     */
    @Transactional
    public boolean expireNextTurnOffer() {
        queueEntryCoreRepository.lockAllQueues();
        Optional<QueueEntry> expiredOffer = queueEntryCoreRepository.findFirstExpiredOffer(clock.instant());
        expiredOffer.ifPresent(this::skipOffer);
        return expiredOffer.isPresent();
    }

    /**
     * Applies an admin change of an activity to the queues. Switching it off ends every play on it (as if
     * the players were kicked) and empties its queue. In every case, free seats are offered again, which
     * covers a capacity increase and offers dropped by the switch-off. Called inside the transaction of the
     * change, which already took the queue lock as its first database call.
     */
    @Transactional
    public void applyActivityChange(Activity activity) {
        queueEntryCoreRepository.lockAllQueues();
        if (!activity.enabled()) {
            closeQueue(activity);
        }
        offerFreeSeats();
    }

    private void closeQueue(Activity activity) {
        Instant now = clock.instant();
        List<QueueEntry> entries = queueEntryCoreRepository.findByActivityId(activity.id());
        List<Play> plays = new ArrayList<>();
        for (QueueEntry entry : entries) {
            if (entry.status() == QueueEntryStatus.PLAYING) {
                plays.add(endPlay(entry, activity, PlayEndReason.ACTIVITY_SWITCHED_OFF, now));
            }
        }
        playCoreRepository.saveAll(plays);
        queueEntryCoreRepository.deleteAll(entries);
    }

    private void skipOffer(QueueEntry skipper) {
        List<QueueEntry> allEntries = queueEntryCoreRepository.findAll();
        QueueRules.SkipOutcome outcome = QueueRules.skip(
                skipper,
                QueueRules.entriesOf(skipper.activityId(), allEntries),
                QueueRules.usersHoldingAnOffer(allEntries));
        if (outcome.leavesQueue()) {
            queueEntryCoreRepository.deleteAll(List.of(skipper));
        } else {
            queueEntryCoreRepository.saveAll(outcome.waitingToSave());
        }
        offerFreeSeats();
    }

    private void offerFreeSeats() {
        Instant now = clock.instant();
        List<QueueEntry> offers = QueueRules.offerFreeSeats(
                activityCoreRepository.findAllEnabled(),
                queueEntryCoreRepository.findAll(),
                now.plus(turnOfferTimeout),
                now.plus(crossActivityTurnOfferTimeout));
        if (!offers.isEmpty()) {
            queueEntryCoreRepository.saveAll(offers);
        }
    }

    // The minimum cycle time is read when the play ends: an admin change during the play applies to it.
    private static Play endPlay(QueueEntry entry, Activity activity, PlayEndReason endReason, Instant now) {
        long playedSeconds = Duration.between(entry.playStartedAt(), now).toSeconds();
        return PlayBuilder.builder()
                .activityId(entry.activityId())
                .userId(entry.userId())
                .startedAt(entry.playStartedAt())
                .endedAt(now)
                .playedSeconds(playedSeconds)
                .counted(QueueRules.countsAsCycle(playedSeconds, activity.minimumCycleSeconds()))
                .endReason(endReason)
                .build();
    }

    // To players, an activity that is off does not exist.
    private Activity enabledActivity(long activityId) {
        return activityCoreRepository
                .findById(activityId)
                .filter(Activity::enabled)
                .orElseThrow(() -> new ActivityNotFoundException(activityId));
    }

    private QueueEntry entryOf(long activityId, long userId) {
        return queueEntryCoreRepository
                .findByActivityIdAndUserId(activityId, userId)
                .orElseThrow(() -> new QueueActionNotAllowedException("You are not in this queue"));
    }

    private ActivityQueue view(long activityId) {
        List<QueueEntry> entries = queueEntryCoreRepository.findByActivityId(activityId);
        Map<Long, String> usernames =
                userService
                        .findAllByIds(entries.stream().map(QueueEntry::userId).toList())
                        .stream()
                        .collect(Collectors.toMap(User::id, User::username, (first, second) -> first));
        Function<QueueEntry, QueuePlayer> toPlayer = entry -> QueuePlayerBuilder.builder()
                .userId(entry.userId())
                .username(usernames.get(entry.userId()))
                .skipCount(entry.skipCount())
                .offerExpiresAt(entry.offerExpiresAt())
                .playStartedAt(entry.playStartedAt())
                .build();
        return ActivityQueueBuilder.builder()
                .activityId(activityId)
                .now(clock.instant())
                .playing(entries.stream()
                        .filter(entry -> entry.status() == QueueEntryStatus.PLAYING)
                        .sorted(Comparator.comparing(QueueEntry::playStartedAt))
                        .map(toPlayer)
                        .toList())
                .offered(entries.stream()
                        .filter(entry -> entry.status() == QueueEntryStatus.OFFERED)
                        .sorted(Comparator.comparing(QueueEntry::offerExpiresAt))
                        .map(toPlayer)
                        .toList())
                .waiting(QueueRules.waitingInOrder(entries).stream()
                        .map(toPlayer)
                        .toList())
                .build();
    }
}
