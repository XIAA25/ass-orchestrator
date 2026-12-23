package com.ass.queue;

import com.ass.domain.events.CyclesCompletedBuilder;
import com.ass.domain.events.TurnOffered;
import com.ass.domain.events.TurnOfferedBuilder;
import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityOverview;
import com.ass.domain.queue.ActivityOverviewBuilder;
import com.ass.domain.queue.ActivityQueue;
import com.ass.domain.queue.ActivityQueueBuilder;
import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.domain.queue.Board;
import com.ass.domain.queue.BoardActivity;
import com.ass.domain.queue.BoardActivityBuilder;
import com.ass.domain.queue.BoardBuilder;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.FairnessCredit;
import com.ass.domain.queue.FairnessCreditBuilder;
import com.ass.domain.queue.Play;
import com.ass.domain.queue.PlayBuilder;
import com.ass.domain.queue.PlayEndReason;
import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import com.ass.domain.queue.QueuePlayer;
import com.ass.domain.queue.QueuePlayerBuilder;
import com.ass.domain.queue.QueueSettings;
import com.ass.domain.queue.QueueStatus;
import com.ass.domain.queue.QueueStatusBuilder;
import com.ass.domain.user.User;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.exceptions.QueueActionNotAllowedException;
import com.ass.exceptions.UserBannedException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.genericrepositories.ActivityCoreRepository;
import com.ass.genericrepositories.ActivityOrderCoreRepository;
import com.ass.genericrepositories.ArcadeSessionCoreRepository;
import com.ass.genericrepositories.CourtesyCooldownCoreRepository;
import com.ass.genericrepositories.FairnessCreditCoreRepository;
import com.ass.genericrepositories.PlayCoreRepository;
import com.ass.genericrepositories.QueueEntryCoreRepository;
import com.ass.genericrepositories.QueueSettingsCoreRepository;
import com.ass.genericrepositories.QueueStateCoreRepository;
import com.ass.services.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Queue actions. Every method that changes queue state is one transaction whose first database call is
 * {@link QueueEntryCoreRepository#lockAllQueues()}: all queue changes run one after another, and each one
 * reads state that the previous one fully committed (ADR-007). Right after the lock, every queue action
 * refuses to run unless a session runs and the queues are not paused ({@link #lockQueuesWhileRunning()});
 * activity edits only check the pause ({@link #lockQueuesWhileNotPaused()}); pause, resume, session start
 * and end, and the expiry of turn offers take the lock without those checks. The rules themselves live in {@link QueueRules}.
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
    private ActivityOrderCoreRepository activityOrderCoreRepository;

    @Autowired
    private QueueStateCoreRepository queueStateCoreRepository;

    @Autowired
    private ArcadeSessionCoreRepository arcadeSessionCoreRepository;

    @Autowired
    private CourtesyCooldownCoreRepository courtesyCooldownCoreRepository;

    @Autowired
    private FairnessCreditCoreRepository fairnessCreditCoreRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private CycleCoinsService cycleCoinsService;

    @Autowired
    private Clock clock;

    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;

    // The admin's settings (accept times, cooldown, maximum catch-up). Read where they are used, inside the
    // transaction that holds the queue lock, so a change applies from the next offer, cooldown or join.
    @Autowired
    private QueueSettingsCoreRepository queueSettingsCoreRepository;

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

    @Transactional(readOnly = true)
    public QueueStatus getStatus() {
        return status();
    }

    /**
     * The first call of every queue action (players' and admins'): takes the queue lock, then refuses to go
     * on unless a session runs and the queues are not paused. No session running works like a pause.
     */
    @Transactional
    public void lockQueuesWhileRunning() {
        lockQueuesWhileNotPaused();
        if (arcadeSessionCoreRepository.findRunning().isEmpty()) {
            throw new QueueActionNotAllowedException("No session is running");
        }
    }

    /**
     * The first call of an activity edit: takes the queue lock, then refuses while the queues are paused.
     * No session is needed, so the admin can prepare activities before the evening (the queues are then
     * empty, so the edit changes no queue).
     */
    @Transactional
    public void lockQueuesWhileNotPaused() {
        queueEntryCoreRepository.lockAllQueues();
        if (queueStateCoreRepository.findPausedSince().isPresent()) {
            throw new QueueActionNotAllowedException("The queues are paused");
        }
    }

    @Transactional
    public ActivityQueue join(long activityId, long userId) {
        lockQueuesWhileRunning();
        enabledActivity(activityId);
        requireAllowedToPlay(userId);
        List<QueueEntry> activityEntries = queueEntryCoreRepository.findByActivityId(activityId);
        if (activityEntries.stream().anyMatch(entry -> entry.userId() == userId)) {
            throw new QueueActionNotAllowedException("You are already in this queue");
        }
        Instant now = clock.instant();
        Optional<Instant> cooldownEnd = courtesyCooldownCoreRepository
                .findExpiry(userId, activityId)
                .filter(expiresAt -> expiresAt.isAfter(now));
        if (cooldownEnd.isPresent()) {
            long secondsRemaining =
                    (Duration.between(now, cooldownEnd.orElseThrow()).toMillis() + 999) / 1000;
            throw new QueueActionNotAllowedException(
                    String.format("Courtesy cooldown: %d s remaining", secondsRemaining));
        }
        addInFairPlace(activityId, userId, activityEntries);
        // Offered a seat at once, the player sees it on the page they just used: nobody has to tell them.
        offerFreeSeats(Set.of(userId));
        return view(activityId);
    }

    @Transactional
    public ActivityQueue leave(long activityId, long userId) {
        lockQueuesWhileRunning();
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
        lockQueuesWhileRunning();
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
        // so a player never plays on two activities. Leaving it counts as leaving it for the cooldown.
        endPlayElsewhere(userId, activityId, now, true);
        queueEntryCoreRepository.saveAll(List.of(QueueEntryBuilder.builder(entry)
                .status(QueueEntryStatus.PLAYING)
                .playStartedAt(now)
                .offerExpiresAt(null)
                .skipCount(0)
                .prioritized(false)
                .build()));
        // Always re-offer: the player no longer holds an offer, so they can now be offered a free seat they
        // were passed over for elsewhere (playing elsewhere allows that), and a switch freed a seat.
        offerFreeSeats();
        return view(activityId);
    }

    @Transactional
    public ActivityQueue skip(long activityId, long userId) {
        lockQueuesWhileRunning();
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
        lockQueuesWhileRunning();
        Activity activity = enabledActivity(activityId);
        List<QueueEntry> activityEntries = queueEntryCoreRepository.findByActivityId(activityId);
        QueueEntry entry = activityEntries.stream()
                .filter(candidate -> candidate.userId() == userId)
                .findFirst()
                .orElseThrow(() -> new QueueActionNotAllowedException("You are not in this queue"));
        if (entry.status() != QueueEntryStatus.PLAYING) {
            throw new QueueActionNotAllowedException("You are not playing");
        }
        Instant now = clock.instant();
        startCooldownIfNobodyWaits(userId, activityId, activityEntries, now);
        savePlays(List.of(endPlay(entry, activity, PlayEndReason.DONE, now, runningSessionId())));
        queueEntryCoreRepository.deleteAll(List.of(entry));
        offerFreeSeats();
        return view(activityId);
    }

    /**
     * Handles the turn offer that expired first, exactly like a skip. One expiry per transaction keeps it
     * identical to a player's own skip. Does nothing while the queues are paused: deadlines stand still.
     *
     * @return false when no offer has expired, the queues are paused, or no session runs
     */
    @Transactional
    public boolean expireNextTurnOffer() {
        queueEntryCoreRepository.lockAllQueues();
        if (queueStateCoreRepository.findPausedSince().isPresent()
                || arcadeSessionCoreRepository.findRunning().isEmpty()) {
            return false;
        }
        Optional<QueueEntry> expiredOffer = queueEntryCoreRepository.findFirstExpiredOffer(clock.instant());
        expiredOffer.ifPresent(this::skipOffer);
        return expiredOffer.isPresent();
    }

    /**
     * Applies an admin change of an activity to the queues. Switching it off ends every play on it (as if
     * the players were kicked) and empties its queue. In every case, free seats are offered again, which
     * covers a capacity increase and offers dropped by the switch-off. Called inside the transaction of the
     * change, which already took the queue lock (and checked the pause) as its first database call.
     */
    @Transactional
    public void applyActivityChange(Activity activity) {
        lockQueuesWhileNotPaused();
        if (!activity.enabled()) {
            closeQueue(activity);
        }
        offerFreeSeats();
    }

    @Transactional(readOnly = true)
    public QueueSettings getSettings() {
        return queueSettingsCoreRepository.find();
    }

    /**
     * Admin: replaces the queue settings (already validated). Takes the queue lock first, so the change lands
     * between two queue actions, never during one. Allowed while paused or without a session: it changes no queue
     * state, only the next offers, cooldowns and joins.
     */
    @Transactional
    public QueueSettings updateSettings(QueueSettings settings) {
        queueEntryCoreRepository.lockAllQueues();
        return queueSettingsCoreRepository.save(settings);
    }

    /**
     * Replaces the order in which the player sees the activities (already checked for duplicates). Takes the queue
     * lock so that two saves by the same player cannot mix. Allowed while paused or without a session: it changes no
     * queue state.
     */
    @Transactional
    public void updateActivityOrder(long userId, List<Long> activityIds) {
        queueEntryCoreRepository.lockAllQueues();
        // An activity that is off is accepted: the admin may switch one off while the player arranges the list.
        List<Long> existingIds =
                activityCoreRepository.findAll().stream().map(Activity::id).toList();
        for (Long activityId : activityIds) {
            if (!existingIds.contains(activityId)) {
                throw new ActivityNotFoundException(activityId);
            }
        }
        activityOrderCoreRepository.replace(userId, activityIds);
    }

    /** Admin: starts a session. Queue actions only work while a session runs. */
    @Transactional
    public ArcadeSession startSession() {
        queueEntryCoreRepository.lockAllQueues();
        if (arcadeSessionCoreRepository.findRunning().isPresent()) {
            throw new QueueActionNotAllowedException("A session is already running");
        }
        return arcadeSessionCoreRepository.save(
                ArcadeSessionBuilder.builder().startedAt(clock.instant()).build());
    }

    /**
     * Admin: ends the running session and resets every queue for next time. Every play ends (recorded as
     * SESSION_ENDED, counted if it reached the minimum cycle time); waiting players and offer holders are
     * removed; cooldowns and a pause are cleared. Allowed while paused: then a play's time counts only up
     * to the pause, since its timer was standing still.
     */
    @Transactional
    public ArcadeSession endSession() {
        queueEntryCoreRepository.lockAllQueues();
        ArcadeSession session = arcadeSessionCoreRepository
                .findRunning()
                .orElseThrow(() -> new QueueActionNotAllowedException("No session is running"));
        Instant now = clock.instant();
        Instant timersStoppedAt = queueStateCoreRepository.findPausedSince().orElse(now);
        Map<Long, Activity> activities =
                activityCoreRepository.findAll().stream().collect(Collectors.toMap(Activity::id, Function.identity()));
        List<QueueEntry> entries = queueEntryCoreRepository.findAll();
        List<Play> plays = new ArrayList<>();
        for (QueueEntry entry : entries) {
            if (entry.status() == QueueEntryStatus.PLAYING) {
                plays.add(endPlay(
                        entry,
                        activities.get(entry.activityId()),
                        PlayEndReason.SESSION_ENDED,
                        now,
                        timersStoppedAt,
                        session.id()));
            }
        }
        savePlays(plays);
        queueEntryCoreRepository.deleteAll(entries);
        courtesyCooldownCoreRepository.deleteAll();
        queueStateCoreRepository.setPausedSince(null);
        return arcadeSessionCoreRepository.save(
                ArcadeSessionBuilder.builder(session).endedAt(now).build());
    }

    /** Pauses every queue from now. Pausing while paused keeps the original pause time. */
    @Transactional
    public QueueStatus pause() {
        queueEntryCoreRepository.lockAllQueues();
        if (queueStateCoreRepository.findPausedSince().isEmpty()) {
            queueStateCoreRepository.setPausedSince(clock.instant());
        }
        return status();
    }

    /**
     * Resumes the queues. Every play start, turn-offer deadline and cooldown end moves later by the time
     * spent paused, so the pause has no effect on cycles, play time or deadlines. Then free seats are
     * offered. Resuming while running changes nothing.
     */
    @Transactional
    public QueueStatus resume() {
        queueEntryCoreRepository.lockAllQueues();
        Optional<Instant> pausedSince = queueStateCoreRepository.findPausedSince();
        if (pausedSince.isPresent()) {
            Duration pauseDuration = Duration.between(pausedSince.orElseThrow(), clock.instant());
            // Bulk updates first, before any queue entry is loaded in this transaction.
            queueEntryCoreRepository.shiftTimers(pauseDuration);
            courtesyCooldownCoreRepository.shiftAll(pauseDuration);
            queueStateCoreRepository.setPausedSince(null);
            offerFreeSeats();
        }
        return status();
    }

    /** Admin: removes the player from the queue, whatever their state. A play ends and counts as kicked. */
    @Transactional
    public ActivityQueue kick(long activityId, long userId) {
        lockQueuesWhileRunning();
        Activity activity = enabledActivity(activityId);
        QueueEntry entry = queueEntryCoreRepository
                .findByActivityIdAndUserId(activityId, userId)
                .orElseThrow(() -> new QueueActionNotAllowedException("That player is not in this queue"));
        if (entry.status() == QueueEntryStatus.PLAYING) {
            savePlays(List.of(endPlay(entry, activity, PlayEndReason.KICKED, clock.instant(), runningSessionId())));
        }
        queueEntryCoreRepository.deleteAll(List.of(entry));
        offerFreeSeats();
        return view(activityId);
    }

    /**
     * For a ban: the player leaves every queue, whatever their state. Allowed at any time. While paused, a play's time
     * counts only up to the pause, as when a session ends, and the free seats are offered when the queues resume.
     */
    @Transactional
    public void removeFromEveryQueue(long userId) {
        queueEntryCoreRepository.lockAllQueues();
        List<QueueEntry> entries = queueEntryCoreRepository.findAll().stream()
                .filter(entry -> entry.userId() == userId)
                .toList();
        Instant now = clock.instant();
        Optional<Instant> pausedSince = queueStateCoreRepository.findPausedSince();
        List<Play> plays = new ArrayList<>();
        for (QueueEntry entry : entries) {
            if (entry.status() == QueueEntryStatus.PLAYING) {
                Activity activity = activityCoreRepository
                        .findById(entry.activityId())
                        .orElseThrow(() -> new ActivityNotFoundException(entry.activityId()));
                plays.add(endPlay(
                        entry, activity, PlayEndReason.KICKED, now, pausedSince.orElse(now), runningSessionId()));
            }
        }
        savePlays(plays);
        queueEntryCoreRepository.deleteAll(entries);
        if (pausedSince.isEmpty()) {
            offerFreeSeats();
        }
    }

    /** Admin: adds the player to the queue like a join (at their fair place), ignoring their courtesy cooldown. */
    @Transactional
    public ActivityQueue add(long activityId, long userId) {
        lockQueuesWhileRunning();
        enabledActivity(activityId);
        requireAllowedToPlay(userId);
        List<QueueEntry> activityEntries = queueEntryCoreRepository.findByActivityId(activityId);
        if (activityEntries.stream().anyMatch(entry -> entry.userId() == userId)) {
            throw new QueueActionNotAllowedException("That player is already in this queue");
        }
        addInFairPlace(activityId, userId, activityEntries);
        offerFreeSeats();
        return view(activityId);
    }

    /**
     * Admin: the player plays on the activity at once. They take a free seat, or the seat they were
     * offered there; with no free seat the admin must kick someone first, so an activity never has more
     * players than seats. A play on another activity ends as a switch (without a courtesy cooldown: the
     * admin decided).
     */
    @Transactional
    public ActivityQueue setPlaying(long activityId, long userId) {
        lockQueuesWhileRunning();
        Activity activity = enabledActivity(activityId);
        requireAllowedToPlay(userId);
        List<QueueEntry> activityEntries = queueEntryCoreRepository.findByActivityId(activityId);
        Optional<QueueEntry> ownEntry = activityEntries.stream()
                .filter(entry -> entry.userId() == userId)
                .findFirst();
        QueueEntryStatus ownStatus = ownEntry.map(QueueEntry::status).orElse(null);
        if (ownStatus == QueueEntryStatus.PLAYING) {
            throw new QueueActionNotAllowedException("That player is already playing here");
        }
        long takenSeats = activityEntries.stream()
                .filter(entry -> entry.status() != QueueEntryStatus.WAITING)
                .count();
        if (ownStatus != QueueEntryStatus.OFFERED && takenSeats >= activity.capacity()) {
            throw new QueueActionNotAllowedException("No free seat: kick someone first");
        }
        Instant now = clock.instant();
        endPlayElsewhere(userId, activityId, now, false);
        QueueEntry playing = ownEntry.map(QueueEntryBuilder::builder)
                .orElseGet(
                        () -> QueueEntryBuilder.builder().activityId(activityId).userId(userId))
                .status(QueueEntryStatus.PLAYING)
                .playStartedAt(now)
                .offerExpiresAt(null)
                .skipCount(0)
                .prioritized(false)
                .build();
        queueEntryCoreRepository.saveAll(List.of(playing));
        offerFreeSeats();
        return view(activityId);
    }

    /**
     * Admin: the waiting player moves to the front of the queue (behind players already prioritized) for their
     * next turn. Prioritizing a player who already is changes nothing. A player holding an offer or playing
     * already has a seat, so only a waiting player can be prioritized.
     */
    @Transactional
    public ActivityQueue prioritize(long activityId, long userId) {
        lockQueuesWhileRunning();
        enabledActivity(activityId);
        List<QueueEntry> activityEntries = queueEntryCoreRepository.findByActivityId(activityId);
        QueueEntry entry = activityEntries.stream()
                .filter(candidate -> candidate.userId() == userId)
                .findFirst()
                .orElseThrow(() -> new QueueActionNotAllowedException("That player is not in this queue"));
        if (entry.status() != QueueEntryStatus.WAITING) {
            throw new QueueActionNotAllowedException("Only a waiting player can be prioritized");
        }
        if (!entry.prioritized()) {
            // Reordering changes nobody's right to a seat, so no seat needs to be offered here.
            queueEntryCoreRepository.saveAll(QueueRules.prioritize(entry, activityEntries));
        }
        return view(activityId);
    }

    /**
     * Places a joining player at their fair place ({@link QueueRules#placeJoiningPlayer}) and records the
     * cycles forgiven and the catch-up, if any. The caller then offers the free seats. Only called by queue actions, so a session runs.
     */
    private void addInFairPlace(long activityId, long userId, List<QueueEntry> activityEntries) {
        long sessionId = runningSessionId();
        Map<Long, FairnessCredit> credits =
                fairnessCreditCoreRepository.findBySessionIdAndActivityId(sessionId, activityId);
        QueueRules.Placement placement = QueueRules.placeJoiningPlayer(
                activityId,
                userId,
                activityEntries,
                QueueRules.fairnessCounts(
                        playCoreRepository.countCountedPlaysPerPlayer(sessionId, activityId), credits),
                queueSettingsCoreRepository.find().maxCatchUpCycles());
        if (placement.forgivenCyclesAdded() > 0 || placement.caughtUp()) {
            FairnessCredit credit = credits.getOrDefault(
                    userId, FairnessCreditBuilder.builder().userId(userId).build());
            fairnessCreditCoreRepository.save(
                    sessionId,
                    activityId,
                    FairnessCreditBuilder.builder(credit)
                            .forgivenCycles(credit.forgivenCycles() + placement.forgivenCyclesAdded())
                            .catchUps(credit.catchUps() + (placement.caughtUp() ? 1 : 0))
                            .build());
        }
        queueEntryCoreRepository.saveAll(placement.waitingToSave());
    }

    /**
     * Ends the player's play on another activity than {@code activityId}, if any, recorded as a switch.
     *
     * @param courtesyCooldown whether leaving that activity can start a courtesy cooldown (a player's own
     *     switch can; an admin's decision cannot)
     */
    private void endPlayElsewhere(long userId, long activityId, Instant now, boolean courtesyCooldown) {
        List<QueueEntry> allEntries = queueEntryCoreRepository.findAll();
        Optional<QueueEntry> playingElsewhere = allEntries.stream()
                .filter(entry -> entry.userId() == userId
                        && entry.activityId() != activityId
                        && entry.status() == QueueEntryStatus.PLAYING)
                .findFirst();
        if (playingElsewhere.isEmpty()) {
            return;
        }
        QueueEntry previous = playingElsewhere.orElseThrow();
        Activity previousActivity = activityCoreRepository
                .findById(previous.activityId())
                .orElseThrow(() -> new ActivityNotFoundException(previous.activityId()));
        if (courtesyCooldown) {
            startCooldownIfNobodyWaits(
                    userId, previous.activityId(), QueueRules.entriesOf(previous.activityId(), allEntries), now);
        }
        savePlays(
                List.of(endPlay(previous, previousActivity, PlayEndReason.SWITCHED_ACTIVITY, now, runningSessionId())));
        queueEntryCoreRepository.deleteAll(List.of(previous));
    }

    // A player leaving an activity nobody is waiting for gets a courtesy cooldown on it (as in v2 and v3), unless
    // the admin switched the cooldown off (0 seconds).
    private void startCooldownIfNobodyWaits(
            long userId, long activityId, List<QueueEntry> activityEntries, Instant now) {
        int cooldownSeconds = queueSettingsCoreRepository.find().courtesyCooldownSeconds();
        if (cooldownSeconds > 0 && QueueRules.nobodyWaiting(activityEntries)) {
            courtesyCooldownCoreRepository.save(userId, activityId, now.plusSeconds(cooldownSeconds));
        }
    }

    private void closeQueue(Activity activity) {
        Instant now = clock.instant();
        Long sessionId = runningSessionId();
        List<QueueEntry> entries = queueEntryCoreRepository.findByActivityId(activity.id());
        List<Play> plays = new ArrayList<>();
        for (QueueEntry entry : entries) {
            if (entry.status() == QueueEntryStatus.PLAYING) {
                plays.add(endPlay(entry, activity, PlayEndReason.ACTIVITY_SWITCHED_OFF, now, sessionId));
            }
        }
        savePlays(plays);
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
        offerFreeSeats(Set.of());
    }

    /** @param alreadyAware players whose own offer is not announced ({@link TurnOffered}) */
    private void offerFreeSeats(Set<Long> alreadyAware) {
        Instant now = clock.instant();
        QueueSettings settings = queueSettingsCoreRepository.find();
        List<Activity> activities = activityCoreRepository.findAllEnabled();
        List<QueueEntry> offers = QueueRules.offerFreeSeats(
                activities,
                queueEntryCoreRepository.findAll(),
                now.plusSeconds(settings.turnOfferSeconds()),
                now.plusSeconds(settings.crossActivityTurnOfferSeconds()));
        if (offers.isEmpty()) {
            return;
        }
        queueEntryCoreRepository.saveAll(offers);
        Map<Long, String> activityNames = activities.stream().collect(Collectors.toMap(Activity::id, Activity::name));
        for (QueueEntry offer : offers) {
            if (!alreadyAware.contains(offer.userId())) {
                // Listeners run after this transaction commits, so none can slow down or undo a queue action.
                applicationEventPublisher.publishEvent(TurnOfferedBuilder.builder()
                        .userId(offer.userId())
                        .activityName(activityNames.get(offer.activityId()))
                        .secondsToAccept(
                                Duration.between(now, offer.offerExpiresAt()).toSeconds())
                        .build());
            }
        }
    }

    /** The only way a play is stored, so that no way of ending one forgets to pay and announce its cycle. */
    private void savePlays(List<Play> plays) {
        playCoreRepository.saveAll(plays);
        List<Play> countedPlays = plays.stream().filter(Play::counted).toList();
        if (!countedPlays.isEmpty()) {
            cycleCoinsService.pay(countedPlays);
            applicationEventPublisher.publishEvent(CyclesCompletedBuilder.builder()
                    .userIds(countedPlays.stream().map(Play::userId).distinct().toList())
                    .build());
        }
    }

    private static Play endPlay(
            QueueEntry entry, Activity activity, PlayEndReason endReason, Instant now, Long sessionId) {
        return endPlay(entry, activity, endReason, now, now, sessionId);
    }

    // The minimum cycle time is read when the play ends: an admin change during the play applies to it.
    // The play's time runs until timersStoppedAt: the pause time if the queues are paused, otherwise now.
    // A play belongs to the running session: queue actions only happen during one, and ending it empties
    // the queues, so a play always starts and ends in the same session.
    private static Play endPlay(
            QueueEntry entry,
            Activity activity,
            PlayEndReason endReason,
            Instant now,
            Instant timersStoppedAt,
            Long sessionId) {
        long playedSeconds =
                Duration.between(entry.playStartedAt(), timersStoppedAt).toSeconds();
        return PlayBuilder.builder()
                .sessionId(sessionId)
                .activityId(entry.activityId())
                .userId(entry.userId())
                .startedAt(entry.playStartedAt())
                .endedAt(now)
                .playedSeconds(playedSeconds)
                .counted(QueueRules.countsAsCycle(playedSeconds, activity.minimumCycleSeconds()))
                .endReason(endReason)
                .build();
    }

    private Long runningSessionId() {
        return arcadeSessionCoreRepository.findRunning().map(ArcadeSession::id).orElse(null);
    }

    // To players, an activity that is off does not exist.
    private Activity enabledActivity(long activityId) {
        return activityCoreRepository
                .findById(activityId)
                .filter(Activity::enabled)
                .orElseThrow(() -> new ActivityNotFoundException(activityId));
    }

    // Checked with the queue lock held, which a ban takes too: a request let in just before the ban is refused here.
    private void requireAllowedToPlay(long userId) {
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (user.isBanned()) {
            throw new UserBannedException();
        }
    }

    private QueueEntry entryOf(long activityId, long userId) {
        return queueEntryCoreRepository
                .findByActivityIdAndUserId(activityId, userId)
                .orElseThrow(() -> new QueueActionNotAllowedException("You are not in this queue"));
    }

    private QueueStatus status() {
        return QueueStatusBuilder.builder()
                .pausedSince(queueStateCoreRepository.findPausedSince().orElse(null))
                .build();
    }

    private ActivityQueue view(long activityId) {
        List<QueueEntry> entries = queueEntryCoreRepository.findByActivityId(activityId);
        // Without a running session the queues are empty, so there is nothing to count.
        Long sessionId = runningSessionId();
        Map<Long, Integer> cycles =
                sessionId == null ? Map.of() : playCoreRepository.countCountedPlaysPerPlayer(sessionId, activityId);
        Map<Long, FairnessCredit> credits = sessionId == null
                ? Map.of()
                : fairnessCreditCoreRepository.findBySessionIdAndActivityId(sessionId, activityId);
        Function<QueueEntry, QueuePlayer> toPlayer = playerMapping(usernamesOf(entries), cycles, credits);
        return ActivityQueueBuilder.builder()
                .activityId(activityId)
                .now(clock.instant())
                .pausedSince(queueStateCoreRepository.findPausedSince().orElse(null))
                .playing(playing(entries, toPlayer))
                .offered(offered(entries, toPlayer))
                .waiting(waiting(entries, toPlayer))
                .build();
    }

    /**
     * Everything the main screen shows, read in one transaction so it is one consistent moment. Each data set
     * is loaded once for all activities, so the number of queries does not grow with the number of activities
     * or players (polling clients call this every few seconds).
     *
     * @param userId who looks at it: the activities come in this player's own order
     */
    @Transactional(readOnly = true)
    public Board getBoard(long userId) {
        Optional<ArcadeSession> session = arcadeSessionCoreRepository.findRunning();
        List<QueueEntry> allEntries = queueEntryCoreRepository.findAll();
        Map<Long, String> usernames = usernamesOf(allEntries);
        // Per activity id, then per user id. Without a running session the queues are empty.
        Map<Long, Map<Long, Integer>> cycles = new HashMap<>();
        Map<Long, Map<Long, FairnessCredit>> credits = Map.of();
        if (session.isPresent()) {
            long sessionId = session.orElseThrow().id();
            for (CycleTotals totals : playCoreRepository.sumCountedPlaysOfSession(sessionId)) {
                cycles.computeIfAbsent(totals.activityId(), activityId -> new HashMap<>())
                        .put(totals.userId(), totals.cycles());
            }
            credits = fairnessCreditCoreRepository.findBySessionId(sessionId);
        }
        QueueSettings queueSettings = queueSettingsCoreRepository.find();
        List<BoardActivity> activities = new ArrayList<>();
        for (Activity activity : enabledActivitiesInOrderOf(userId)) {
            List<QueueEntry> entries = QueueRules.entriesOf(activity.id(), allEntries);
            Function<QueueEntry, QueuePlayer> toPlayer = playerMapping(
                    usernames,
                    cycles.getOrDefault(activity.id(), Map.of()),
                    credits.getOrDefault(activity.id(), Map.of()));
            activities.add(BoardActivityBuilder.builder()
                    .id(activity.id())
                    .name(activity.name())
                    .capacity(activity.capacity())
                    .coinsPerCycle(activity.coinsPerCycleOr(queueSettings.coinsPerCycle()))
                    .playing(playing(entries, toPlayer))
                    .offered(offered(entries, toPlayer))
                    .waiting(waiting(entries, toPlayer))
                    .build());
        }
        return BoardBuilder.builder()
                .now(clock.instant())
                .pausedSince(queueStateCoreRepository.findPausedSince().orElse(null))
                .session(session.orElse(null))
                .activities(activities)
                .queueSettings(queueSettings)
                .build();
    }

    // Only for display. Seats are always offered in the order of findAllEnabled (by name), the same for everyone.
    private List<Activity> enabledActivitiesInOrderOf(long userId) {
        List<Long> order = activityOrderCoreRepository.findActivityIdsInOrder(userId);
        Map<Long, Integer> places = new HashMap<>();
        for (int index = 0; index < order.size(); index++) {
            places.put(order.get(index), index);
        }
        // The sort is stable: activities without a place come last and stay sorted by name.
        return activityCoreRepository.findAllEnabled().stream()
                .sorted(Comparator.comparingInt(activity -> places.getOrDefault(activity.id(), Integer.MAX_VALUE)))
                .toList();
    }

    private Map<Long, String> usernamesOf(List<QueueEntry> entries) {
        return userService
                .findAllByIds(
                        entries.stream().map(QueueEntry::userId).distinct().toList())
                .stream()
                .collect(Collectors.toMap(User::id, User::username, (first, second) -> first));
    }

    /** How a queue entry is shown, given each player's name, cycles and fairness credit on its activity. */
    private static Function<QueueEntry, QueuePlayer> playerMapping(
            Map<Long, String> usernames, Map<Long, Integer> cycles, Map<Long, FairnessCredit> credits) {
        return entry -> {
            Optional<FairnessCredit> credit = Optional.ofNullable(credits.get(entry.userId()));
            return QueuePlayerBuilder.builder()
                    .userId(entry.userId())
                    .username(usernames.get(entry.userId()))
                    .skipCount(entry.skipCount())
                    .offerExpiresAt(entry.offerExpiresAt())
                    .playStartedAt(entry.playStartedAt())
                    .cycles(cycles.getOrDefault(entry.userId(), 0))
                    .forgivenCycles(credit.map(FairnessCredit::forgivenCycles).orElse(0))
                    .catchUps(credit.map(FairnessCredit::catchUps).orElse(0))
                    .prioritized(entry.prioritized())
                    .build();
        };
    }

    // Players in the order they started playing.
    private static List<QueuePlayer> playing(List<QueueEntry> entries, Function<QueueEntry, QueuePlayer> toPlayer) {
        return entries.stream()
                .filter(entry -> entry.status() == QueueEntryStatus.PLAYING)
                .sorted(Comparator.comparing(QueueEntry::playStartedAt))
                .map(toPlayer)
                .toList();
    }

    // Offer holders, the deadline closest first.
    private static List<QueuePlayer> offered(List<QueueEntry> entries, Function<QueueEntry, QueuePlayer> toPlayer) {
        return entries.stream()
                .filter(entry -> entry.status() == QueueEntryStatus.OFFERED)
                .sorted(Comparator.comparing(QueueEntry::offerExpiresAt))
                .map(toPlayer)
                .toList();
    }

    private static List<QueuePlayer> waiting(List<QueueEntry> entries, Function<QueueEntry, QueuePlayer> toPlayer) {
        return QueueRules.waitingInOrder(entries).stream().map(toPlayer).toList();
    }
}
