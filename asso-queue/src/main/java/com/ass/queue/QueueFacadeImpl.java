package com.ass.queue;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.ActivityOverview;
import com.ass.domain.queue.ActivityQueue;
import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.Board;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.QueueSettings;
import com.ass.domain.queue.QueueStatus;
import com.ass.domain.queue.SessionSummary;
import com.ass.exceptions.ActivityNameAlreadyTakenException;
import com.ass.exceptions.ActivityNotFoundException;
import com.ass.exceptions.InvalidActivityException;
import com.ass.exceptions.InvalidActivityOrderException;
import com.ass.exceptions.InvalidQueueSettingsException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.ActivityCoreRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class QueueFacadeImpl implements QueueFacade {

    static final int NAME_MAX_LENGTH = 50;
    static final int CAPACITY_MIN = 1;
    static final int CAPACITY_MAX = 100;
    static final int MINIMUM_CYCLE_SECONDS_MAX = 3600;
    static final int TURN_OFFER_SECONDS_MIN = 30;
    static final int TURN_OFFER_SECONDS_MAX = 600;
    static final int CROSS_ACTIVITY_TURN_OFFER_SECONDS_MIN = 10;
    static final int CROSS_ACTIVITY_TURN_OFFER_SECONDS_MAX = 300;
    static final int COURTESY_COOLDOWN_SECONDS_MAX = 300;
    static final int MAX_CATCH_UP_CYCLES_MAX = 10;
    static final int COINS_PER_CYCLE_MAX = 1_000_000;

    @Autowired
    private ActivityCoreRepository activityCoreRepository;

    @Autowired
    private QueueService queueService;

    @Autowired
    private SessionHistoryService sessionHistoryService;

    @Override
    public List<ActivityOverview> listEnabledActivities() {
        return queueService.listEnabledActivities();
    }

    @Override
    public List<Activity> listAllActivities() {
        return activityCoreRepository.findAll();
    }

    @Override
    public Activity getActivity(long id) {
        return activityCoreRepository.findById(id).orElseThrow(() -> new ActivityNotFoundException(id));
    }

    @Override
    public Activity createActivity(Activity activity) {
        String name = validate(activity);
        rejectNameTakenByAnotherActivity(name, null);
        return activityCoreRepository.save(ActivityBuilder.builder()
                .name(name)
                .capacity(activity.capacity())
                .minimumCycleSeconds(activity.minimumCycleSeconds())
                .coinsPerCycle(activity.coinsPerCycle())
                .enabled(true)
                .build());
    }

    // One transaction: the change and its effect on the queues commit together. The queue lock comes
    // first, before any read, because switching off or resizing an activity changes queue state (ADR-007).
    // An activity edit is refused while the queues are paused, but needs no running session.
    @Override
    @Transactional
    public Activity updateActivity(long id, Activity activity) {
        queueService.lockQueuesWhileNotPaused();
        getActivity(id);
        String name = validate(activity);
        rejectNameTakenByAnotherActivity(name, id);
        Activity updated = activityCoreRepository.save(ActivityBuilder.builder()
                .id(id)
                .name(name)
                .capacity(activity.capacity())
                .minimumCycleSeconds(activity.minimumCycleSeconds())
                .coinsPerCycle(activity.coinsPerCycle())
                .enabled(activity.enabled())
                .build());
        queueService.applyActivityChange(updated);
        return updated;
    }

    @Override
    public Board getBoard(long userId) {
        return queueService.getBoard(userId);
    }

    @Override
    public void updateActivityOrder(long userId, List<Long> activityIds) {
        if (new HashSet<>(activityIds).size() < activityIds.size()) {
            throw new InvalidActivityOrderException("An activity can only have one place in the order");
        }
        queueService.updateActivityOrder(userId, activityIds);
    }

    @Override
    public QueueSettings getQueueSettings() {
        return queueService.getSettings();
    }

    @Override
    public QueueSettings updateQueueSettings(QueueSettings queueSettings) {
        validate(queueSettings);
        return queueService.updateSettings(queueSettings);
    }

    @Override
    public ActivityQueue getQueue(long activityId) {
        return queueService.getQueue(activityId);
    }

    @Override
    public ActivityQueue join(long activityId, long userId) {
        return queueService.join(activityId, userId);
    }

    @Override
    public ActivityQueue leave(long activityId, long userId) {
        return queueService.leave(activityId, userId);
    }

    @Override
    public ActivityQueue accept(long activityId, long userId) {
        return queueService.accept(activityId, userId);
    }

    @Override
    public ActivityQueue skip(long activityId, long userId) {
        return queueService.skip(activityId, userId);
    }

    @Override
    public ActivityQueue done(long activityId, long userId) {
        return queueService.done(activityId, userId);
    }

    @Override
    public QueueStatus getStatus() {
        return queueService.getStatus();
    }

    @Override
    public QueueStatus pause() {
        return queueService.pause();
    }

    @Override
    public QueueStatus resume() {
        return queueService.resume();
    }

    @Override
    public ActivityQueue kick(long activityId, long userId) {
        return queueService.kick(activityId, userId);
    }

    @Override
    public void removeFromEveryQueue(long userId) {
        queueService.removeFromEveryQueue(userId);
    }

    @Override
    public ActivityQueue add(long activityId, long userId) {
        return queueService.add(activityId, userId);
    }

    @Override
    public ActivityQueue setPlaying(long activityId, long userId) {
        return queueService.setPlaying(activityId, userId);
    }

    @Override
    public ActivityQueue prioritize(long activityId, long userId) {
        return queueService.prioritize(activityId, userId);
    }

    private static void validate(QueueSettings settings) {
        requireBetween(
                settings.turnOfferSeconds(),
                TURN_OFFER_SECONDS_MIN,
                TURN_OFFER_SECONDS_MAX,
                "Time to accept a turn must be between %d and %d seconds");
        requireBetween(
                settings.crossActivityTurnOfferSeconds(),
                CROSS_ACTIVITY_TURN_OFFER_SECONDS_MIN,
                CROSS_ACTIVITY_TURN_OFFER_SECONDS_MAX,
                "Time to accept while playing elsewhere must be between %d and %d seconds");
        if (settings.crossActivityTurnOfferSeconds() > settings.turnOfferSeconds()) {
            throw new InvalidQueueSettingsException(
                    "Time to accept while playing elsewhere cannot be longer than the time to accept a turn");
        }
        requireBetween(
                settings.courtesyCooldownSeconds(),
                0,
                COURTESY_COOLDOWN_SECONDS_MAX,
                "Courtesy cooldown must be between %d and %d seconds");
        requireBetween(
                settings.maxCatchUpCycles(),
                0,
                MAX_CATCH_UP_CYCLES_MAX,
                "Maximum catch-up must be between %d and %d cycles");
        requireBetween(settings.coinsPerCycle(), 0, COINS_PER_CYCLE_MAX, "Coins per cycle must be between %d and %d");
    }

    private static void requireBetween(int value, int min, int max, String messageFormat) {
        if (value < min || value > max) {
            throw new InvalidQueueSettingsException(String.format(messageFormat, min, max));
        }
    }

    /** Validates the editable fields and returns the trimmed name to store. */
    private static String validate(Activity activity) {
        String name = activity.name() == null ? "" : activity.name().trim();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new InvalidActivityException("Name must be 1 to " + NAME_MAX_LENGTH + " characters long");
        }
        if (activity.capacity() < CAPACITY_MIN || activity.capacity() > CAPACITY_MAX) {
            throw new InvalidActivityException("Capacity must be between " + CAPACITY_MIN + " and " + CAPACITY_MAX);
        }
        if (activity.minimumCycleSeconds() < 0 || activity.minimumCycleSeconds() > MINIMUM_CYCLE_SECONDS_MAX) {
            throw new InvalidActivityException(
                    "Minimum cycle time must be between 0 and " + MINIMUM_CYCLE_SECONDS_MAX + " seconds");
        }
        if (activity.coinsPerCycle() != null
                && (activity.coinsPerCycle() < 0 || activity.coinsPerCycle() > COINS_PER_CYCLE_MAX)) {
            throw new InvalidActivityException("Coins per cycle must be between 0 and " + COINS_PER_CYCLE_MAX);
        }
        return name;
    }

    // Gives a clear error in the common case. Renaming an activity to its own name with different
    // capitalisation is allowed. The database's unique index covers concurrent writes.
    private void rejectNameTakenByAnotherActivity(String name, Long ownId) {
        boolean takenByAnotherActivity = activityCoreRepository
                .findByNameIgnoreCase(name)
                .filter(sameName -> !sameName.id().equals(ownId))
                .isPresent();
        if (takenByAnotherActivity) {
            throw new ActivityNameAlreadyTakenException(name);
        }
    }

    @Override
    public ArcadeSession startSession() {
        return queueService.startSession();
    }

    @Override
    public ArcadeSession endSession() {
        return queueService.endSession();
    }

    @Override
    public List<ArcadeSession> listSessions() {
        return sessionHistoryService.listSessions();
    }

    @Override
    public SessionSummary getSessionSummary(long sessionId) {
        return sessionHistoryService.getSessionSummary(sessionId);
    }

    @Override
    public SessionSummary getCurrentSessionSummary() {
        return sessionHistoryService.getCurrentSessionSummary();
    }

    @Override
    public List<CycleTotals> sumCycles(Collection<Long> userIds) {
        return sessionHistoryService.sumCycles(userIds);
    }

    @Override
    public List<CycleTotals> sumCyclesAfter(long userId, Instant after) {
        return sessionHistoryService.sumCyclesAfter(userId, after);
    }
}
