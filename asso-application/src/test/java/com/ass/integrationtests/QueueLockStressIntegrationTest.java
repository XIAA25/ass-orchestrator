package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.exceptions.QueueActionNotAllowedException;
import com.ass.facades.QueueFacade;
import com.ass.queue.QueueService;
import com.ass.services.UserService;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Stress test of the queue lock (ADR-007). Many threads fire random queue actions at the same time
 * (joins, leaves, accepts, skips, dones, turn-offer expiries, admin edits, clock ticks) while a checker
 * thread keeps verifying the queue invariants in the database.
 *
 * <p>Every action commits atomically under the lock, so every committed state must satisfy the
 * invariants, mid-run as well as at the end. Each invariant is a single SQL statement, which PostgreSQL
 * evaluates on one consistent snapshot.
 */
class QueueLockStressIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void startTheSession() {
        startSession();
    }

    private static final int PLAYERS = 12;
    private static final int ACTIONS_PER_PLAYER = 120;
    private static final String[] PLAYER_ACTIONS = {"join", "join", "leave", "accept", "accept", "skip", "done"};

    /** Each query counts violations of one invariant; all must stay 0. */
    private static final Map<String, String> INVARIANTS = Map.ofEntries(
            Map.entry(
                    "a player is in the same queue at most once",
                    "SELECT count(*) FROM (SELECT activity_id, user_id FROM queue_entry"
                            + " GROUP BY activity_id, user_id HAVING count(*) > 1) duplicates"),
            Map.entry(
                    "a player holds at most one turn offer",
                    "SELECT count(*) FROM (SELECT user_id FROM queue_entry WHERE status = 'OFFERED'"
                            + " GROUP BY user_id HAVING count(*) > 1) offered_twice"),
            Map.entry(
                    "a player plays on at most one activity",
                    "SELECT count(*) FROM (SELECT user_id FROM queue_entry WHERE status = 'PLAYING'"
                            + " GROUP BY user_id HAVING count(*) > 1) playing_twice"),
            Map.entry(
                    "an activity never has more offered + playing players than seats",
                    "SELECT count(*) FROM queue_activity a WHERE"
                            + " (SELECT count(*) FROM queue_entry e WHERE e.activity_id = a.id AND e.status <> 'WAITING')"
                            + " > a.capacity"),
            Map.entry(
                    "no seat stays free while a player who could take it is waiting",
                    "SELECT count(*) FROM queue_activity a WHERE a.enabled"
                            + " AND (SELECT count(*) FROM queue_entry e WHERE e.activity_id = a.id AND e.status <> 'WAITING')"
                            + " < a.capacity"
                            + " AND EXISTS (SELECT 1 FROM queue_entry w WHERE w.activity_id = a.id AND w.status = 'WAITING'"
                            + " AND NOT EXISTS (SELECT 1 FROM queue_entry b WHERE b.user_id = w.user_id AND b.status = 'OFFERED'))"),
            Map.entry(
                    "a player has at most one courtesy cooldown per activity",
                    "SELECT count(*) FROM (SELECT user_id, activity_id FROM queue_cooldown"
                            + " GROUP BY user_id, activity_id HAVING count(*) > 1) cooldown_twice"),
            Map.entry(
                    "no queue entry exists while no session runs, and at most one session runs",
                    "SELECT (CASE WHEN EXISTS (SELECT 1 FROM queue_entry)"
                            + " AND NOT EXISTS (SELECT 1 FROM queue_arcade_session WHERE ended_at IS NULL) THEN 1 ELSE 0 END)"
                            + " + (SELECT GREATEST(count(*) - 1, 0) FROM queue_arcade_session WHERE ended_at IS NULL)"),
            Map.entry(
                    "waiting players of an activity have distinct positions",
                    "SELECT count(*) FROM (SELECT activity_id, position FROM queue_entry WHERE status = 'WAITING'"
                            + " GROUP BY activity_id, position HAVING count(*) > 1) same_place"),
            Map.entry(
                    "offer deadline and play start match the status",
                    "SELECT count(*) FROM queue_entry WHERE"
                            + " (status = 'WAITING' AND (offer_expires_at IS NOT NULL OR play_started_at IS NOT NULL))"
                            + " OR (status = 'OFFERED' AND (offer_expires_at IS NULL OR play_started_at IS NOT NULL))"
                            + " OR (status = 'PLAYING' AND (play_started_at IS NULL OR offer_expires_at IS NOT NULL))"),
            Map.entry(
                    "a player has at most one fairness credit per session and activity",
                    "SELECT count(*) FROM (SELECT session_id, user_id, activity_id FROM queue_fairness_credit"
                            + " GROUP BY session_id, user_id, activity_id HAVING count(*) > 1) credit_twice"),
            Map.entry(
                    "only a waiting player or one holding an offer can be prioritized",
                    "SELECT count(*) FROM queue_entry WHERE prioritized AND status = 'PLAYING'"),
            Map.entry(
                    "forgiven cycles and catch-ups are never negative",
                    "SELECT count(*) FROM queue_fairness_credit WHERE forgiven_cycles < 0 OR catch_ups < 0"));

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueService queueService;

    @Autowired
    private UserService userService;

    @Test
    void randomConcurrentActionsNeverBreakTheQueueInvariants() throws Exception {
        List<Activity> activities =
                List.of(activity("one-seat", 1), activity("two-seats", 2), activity("three-seats", 3));
        List<Long> players = new ArrayList<>();
        for (int index = 0; index < PLAYERS; index++) {
            players.add(userService
                    .registerPlayer(UserRegistrationBuilder.builder()
                            .username("stress" + index)
                            .password("player-password")
                            .build())
                    .id());
        }
        Map<String, AtomicInteger> succeeded = new ConcurrentHashMap<>();
        List<Throwable> unexpected = new CopyOnWriteArrayList<>();
        List<String> violations = new CopyOnWriteArrayList<>();
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicInteger checks = new AtomicInteger();
        CountDownLatch start = new CountDownLatch(1);

        try (ExecutorService executor = Executors.newFixedThreadPool(PLAYERS + 3)) {
            List<Future<?>> workers = new ArrayList<>();
            for (long player : players) {
                workers.add(executor.submit(() -> {
                    awaitQuietly(start);
                    for (int step = 0; step < ACTIONS_PER_PLAYER; step++) {
                        long activityId = activities
                                .get(ThreadLocalRandom.current().nextInt(activities.size()))
                                .id();
                        String action =
                                PLAYER_ACTIONS[ThreadLocalRandom.current().nextInt(PLAYER_ACTIONS.length)];
                        try {
                            playerAction(action, activityId, player);
                            succeeded
                                    .computeIfAbsent(action, key -> new AtomicInteger())
                                    .incrementAndGet();
                        } catch (QueueActionNotAllowedException expected) {
                            // A random action is often not allowed in the player's current state: that's fine.
                        } catch (Throwable failure) {
                            unexpected.add(failure);
                        }
                    }
                }));
            }
            // Admin queue actions and short pauses, racing everything else.
            workers.add(executor.submit(() -> {
                awaitQuietly(start);
                for (int step = 0; step < 300; step++) {
                    long activityId = activities
                            .get(ThreadLocalRandom.current().nextInt(activities.size()))
                            .id();
                    long player = players.get(ThreadLocalRandom.current().nextInt(players.size()));
                    int choice = ThreadLocalRandom.current().nextInt(20);
                    try {
                        if (choice == 19) {
                            queueFacade.endSession();
                            queueFacade.startSession();
                            succeeded
                                    .computeIfAbsent("session", key -> new AtomicInteger())
                                    .incrementAndGet();
                        } else if (choice <= 1) {
                            queueFacade.pause();
                            queueFacade.resume();
                            succeeded
                                    .computeIfAbsent("pause", key -> new AtomicInteger())
                                    .incrementAndGet();
                        } else if (choice <= 6) {
                            queueFacade.kick(activityId, player);
                            succeeded
                                    .computeIfAbsent("kick", key -> new AtomicInteger())
                                    .incrementAndGet();
                        } else if (choice <= 11) {
                            queueFacade.add(activityId, player);
                            succeeded
                                    .computeIfAbsent("add", key -> new AtomicInteger())
                                    .incrementAndGet();
                        } else if (choice <= 15) {
                            queueFacade.setPlaying(activityId, player);
                            succeeded
                                    .computeIfAbsent("set-playing", key -> new AtomicInteger())
                                    .incrementAndGet();
                        } else {
                            queueFacade.prioritize(activityId, player);
                            succeeded
                                    .computeIfAbsent("prioritize", key -> new AtomicInteger())
                                    .incrementAndGet();
                        }
                    } catch (QueueActionNotAllowedException expected) {
                        // Not allowed in the current state (paused, not in the queue, no free seat...): fine.
                    } catch (Throwable failure) {
                        unexpected.add(failure);
                    }
                }
            }));
            // Background effects that also take the lock: expiries, admin edits, and time moving on.
            workers.add(executor.submit(() -> {
                awaitQuietly(start);
                for (int step = 0; step < 150; step++) {
                    try {
                        mutableClock.advance(
                                Duration.ofSeconds(ThreadLocalRandom.current().nextInt(5, 40)));
                        while (queueService.expireNextTurnOffer()) {
                            succeeded
                                    .computeIfAbsent("expire", key -> new AtomicInteger())
                                    .incrementAndGet();
                        }
                        Activity edited =
                                activities.get(ThreadLocalRandom.current().nextInt(activities.size()));
                        queueFacade.updateActivity(
                                edited.id(),
                                ActivityBuilder.builder(edited)
                                        .minimumCycleSeconds(
                                                ThreadLocalRandom.current().nextInt(0, 60))
                                        .build());
                    } catch (QueueActionNotAllowedException expected) {
                        // Refused while the admin thread has the queues paused: fine.
                    } catch (Throwable failure) {
                        unexpected.add(failure);
                    }
                }
            }));
            Future<?> checker = executor.submit(() -> {
                awaitQuietly(start);
                while (running.get()) {
                    checkInvariants(violations);
                    checks.incrementAndGet();
                }
            });

            start.countDown();
            for (Future<?> worker : workers) {
                worker.get();
            }
            running.set(false);
            checker.get();
        }
        checkInvariants(violations);

        assertThat(unexpected).isEmpty();
        assertThat(violations).isEmpty();
        // Guards against a test that passes because nothing happened. "add", "set-playing" and "prioritize" are
        // left out: under contention they are often refused (player already in the queue, no free seat, not
        // waiting), and AdminQueueIntegrationTest and FairQueueIntegrationTest check that they work. Here they
        // only have to never break an invariant.
        assertThat(checks.get()).isGreaterThan(10);
        for (String action : List.of("join", "leave", "accept", "skip", "done", "expire", "pause", "kick", "session")) {
            assertThat(succeeded.getOrDefault(action, new AtomicInteger()).get())
                    .as("successful %s actions", action)
                    .isPositive();
        }
    }

    private void playerAction(String action, long activityId, long player) {
        switch (action) {
            case "join" -> queueFacade.join(activityId, player);
            case "leave" -> queueFacade.leave(activityId, player);
            case "accept" -> queueFacade.accept(activityId, player);
            case "skip" -> queueFacade.skip(activityId, player);
            case "done" -> queueFacade.done(activityId, player);
            default -> throw new IllegalArgumentException(action);
        }
    }

    private void checkInvariants(List<String> violations) {
        for (Map.Entry<String, String> invariant : INVARIANTS.entrySet()) {
            Integer count = jdbcTemplate.queryForObject(invariant.getValue(), Integer.class);
            if (count != null && count > 0) {
                violations.add(invariant.getKey() + " (" + count + " violations)");
            }
        }
    }

    private Activity activity(String name, int capacity) {
        return queueFacade.createActivity(ActivityBuilder.builder()
                .name(name)
                .capacity(capacity)
                .minimumCycleSeconds(30)
                .build());
    }

    private static void awaitQuietly(CountDownLatch start) {
        try {
            start.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted before the stress run started", e);
        }
    }
}
