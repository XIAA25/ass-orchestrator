package com.ass.integrationtests;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.exceptions.QueueActionNotAllowedException;
import com.ass.facades.QueueFacade;
import com.ass.services.UserService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Queue actions sent at the same moment. Each test asserts an invariant that only holds if every queue
 * change runs under the single queue lock (ADR-007).
 */
class QueueConcurrencyIntegrationTest extends AbstractIntegrationTest {

    @BeforeEach
    void startTheSession() {
        startSession();
    }

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private UserService userService;

    @Test
    void manyPlayersJoiningAtOnceGetOneSeatOfferAndDistinctWaitingPlaces() throws Exception {
        long maimai = activity("maimai", 1);
        List<Long> players = new ArrayList<>();
        for (int index = 0; index < 8; index++) {
            players.add(user("player" + index));
        }

        List<Callable<Object>> joins = new ArrayList<>();
        for (long player : players) {
            joins.add(() -> queueFacade.join(maimai, player));
        }
        assertThat(runAtOnce(joins)).containsOnlyNulls();

        assertThat(count("SELECT count(*) FROM queue_entry WHERE status = 'OFFERED'"))
                .isEqualTo(1);
        assertThat(count("SELECT count(*) FROM queue_entry WHERE status = 'WAITING'"))
                .isEqualTo(7);
        // Positions only order the waiting players (QueueEntry): the 7 waiting ones must all differ.
        assertThat(count("SELECT count(DISTINCT position) FROM queue_entry WHERE status = 'WAITING'"))
                .isEqualTo(7);
    }

    @Test
    void aPlayerJoiningTheSameQueueTwiceAtOnceIsInItOnce() throws Exception {
        long maimai = activity("maimai", 1);
        long alice = user("alice");

        List<Throwable> failures =
                runAtOnce(List.of(() -> queueFacade.join(maimai, alice), () -> queueFacade.join(maimai, alice)));

        assertThat(failures)
                .filteredOn(failure -> failure != null)
                .singleElement()
                .isInstanceOf(QueueActionNotAllowedException.class);
        assertThat(count("SELECT count(*) FROM queue_entry")).isEqualTo(1);
    }

    @Test
    void aPlayerJoiningTwoFreeActivitiesAtOnceIsOfferedOnlyOneSeat() throws Exception {
        // Repeated because a race, if any, does not show up on every run.
        for (int round = 0; round < 10; round++) {
            long first = activity("first" + round, 1);
            long second = activity("second" + round, 1);
            long player = user("player" + round);

            assertThat(runAtOnce(
                            List.of(() -> queueFacade.join(first, player), () -> queueFacade.join(second, player))))
                    .containsOnlyNulls();

            Map<String, Object> statuses = jdbcTemplate.queryForMap(
                    "SELECT count(*) FILTER (WHERE status = 'OFFERED') AS offered,"
                            + " count(*) FILTER (WHERE status = 'WAITING') AS waiting"
                            + " FROM queue_entry WHERE user_id = ?",
                    player);
            assertThat(statuses).containsEntry("offered", 1L).containsEntry("waiting", 1L);
        }
    }

    @Test
    void aTurnOfferSkippedTwiceAtOnceIsSkippedOnce() throws Exception {
        long maimai = activity("maimai", 1);
        long alice = user("alice");
        long bob = user("bob");
        queueFacade.join(maimai, alice);
        queueFacade.join(maimai, bob);

        List<Throwable> failures =
                runAtOnce(List.of(() -> queueFacade.skip(maimai, alice), () -> queueFacade.skip(maimai, alice)));

        assertThat(failures)
                .filteredOn(failure -> failure != null)
                .singleElement()
                .isInstanceOf(QueueActionNotAllowedException.class);
        assertThat(jdbcTemplate.queryForMap("SELECT status, skip_count FROM queue_entry WHERE user_id = ?", alice))
                .containsEntry("status", "WAITING")
                .containsEntry("skip_count", 1);
    }

    @Test
    void switchingActivityAndFinishingTheCurrentPlayAtOnceEndThatPlayExactlyOnce() throws Exception {
        // Repeated because the two orders (done first, or switch first) depend on timing.
        for (int round = 0; round < 10; round++) {
            long current = activity("current" + round, 1);
            long next = activity("next" + round, 1);
            long player = user("player" + round);
            queueFacade.join(current, player);
            queueFacade.accept(current, player);
            queueFacade.join(next, player); // offered while playing: accepting switches

            List<Throwable> failures =
                    runAtOnce(List.of(() -> queueFacade.done(current, player), () -> queueFacade.accept(next, player)));

            // Done first: a normal accept follows. Switch first: done finds no play and is refused.
            assertThat(failures)
                    .filteredOn(failure -> failure != null)
                    .allSatisfy(failure -> assertThat(failure).isInstanceOf(QueueActionNotAllowedException.class));
            assertThat(count("SELECT count(*) FROM queue_play WHERE activity_id = " + current))
                    .isEqualTo(1);
            assertThat(count("SELECT count(*) FROM queue_entry WHERE status = 'PLAYING' AND user_id = " + player))
                    .isEqualTo(1);
            assertThat(count("SELECT count(*) FROM queue_entry WHERE status = 'PLAYING' AND activity_id = " + next))
                    .isEqualTo(1);
        }
    }

    @Test
    void noQueueChangeCommitsAfterAPauseHasTakenEffect() throws Exception {
        // Repeated because the race, without the lock, depends on timing.
        for (int round = 0; round < 5; round++) {
            long activityId = activity("pause-race" + round, 1);
            List<Callable<Object>> tasks = new ArrayList<>();
            for (int index = 0; index < 12; index++) {
                long player = user("pause-race" + round + "-" + index);
                tasks.add(() -> queueFacade.join(activityId, player));
            }
            AtomicInteger entriesWhenPaused = new AtomicInteger(-1);
            tasks.add(() -> {
                queueFacade.pause();
                entriesWhenPaused.set(count("SELECT count(*) FROM queue_entry WHERE activity_id = " + activityId));
                return null;
            });

            List<Throwable> failures = runAtOnce(tasks);

            assertThat(failures)
                    .filteredOn(failure -> failure != null)
                    .allSatisfy(failure -> assertThat(failure)
                            .isInstanceOf(QueueActionNotAllowedException.class)
                            .hasMessage("The queues are paused"));
            // Every join either committed before the pause took effect, or was refused: none slipped in after.
            assertThat(count("SELECT count(*) FROM queue_entry WHERE activity_id = " + activityId))
                    .isEqualTo(entriesWhenPaused.get());
            queueFacade.resume();
        }
    }

    @Test
    void anAdminKickRacingThePlayersDoneEndsThePlayExactlyOnce() throws Exception {
        for (int round = 0; round < 10; round++) {
            long maimai = activity("kick-race" + round, 1);
            long player = user("player" + round);
            queueFacade.join(maimai, player);
            queueFacade.accept(maimai, player);

            List<Throwable> failures =
                    runAtOnce(List.of(() -> queueFacade.kick(maimai, player), () -> queueFacade.done(maimai, player)));

            assertThat(failures)
                    .filteredOn(failure -> failure != null)
                    .singleElement()
                    .isInstanceOf(QueueActionNotAllowedException.class);
            assertThat(count("SELECT count(*) FROM queue_play WHERE activity_id = " + maimai))
                    .isEqualTo(1);
            assertThat(count("SELECT count(*) FROM queue_entry WHERE activity_id = " + maimai))
                    .isZero();
        }
    }

    @Test
    void noQueueChangeCommitsAfterTheSessionHasEnded() throws Exception {
        for (int round = 0; round < 5; round++) {
            long activityId = activity("end-race" + round, 1);
            List<Callable<Object>> tasks = new ArrayList<>();
            for (int index = 0; index < 12; index++) {
                long player = user("end-race" + round + "-" + index);
                tasks.add(() -> queueFacade.join(activityId, player));
            }
            tasks.add(() -> queueFacade.endSession());

            List<Throwable> failures = runAtOnce(tasks);

            assertThat(failures)
                    .filteredOn(failure -> failure != null)
                    .allSatisfy(failure -> assertThat(failure)
                            .isInstanceOf(QueueActionNotAllowedException.class)
                            .hasMessage("No session is running"));
            // Joins committed before the end were kicked by it; none may slip in after it.
            assertThat(count("SELECT count(*) FROM queue_entry")).isZero();
            queueFacade.startSession();
        }
    }

    @Test
    void endingTheSessionRacingDonesRecordsEachPlayExactlyOnce() throws Exception {
        for (int round = 0; round < 5; round++) {
            List<Long> activities = new ArrayList<>();
            List<Long> players = new ArrayList<>();
            for (int index = 0; index < 4; index++) {
                long activityId = activity("done-race" + round + "-" + index, 1);
                long player = user("done-race" + round + "-" + index);
                queueFacade.join(activityId, player);
                queueFacade.accept(activityId, player);
                activities.add(activityId);
                players.add(player);
            }
            List<Callable<Object>> tasks = new ArrayList<>();
            for (int index = 0; index < 4; index++) {
                long activityId = activities.get(index);
                long player = players.get(index);
                tasks.add(() -> queueFacade.done(activityId, player));
            }
            tasks.add(() -> queueFacade.endSession());

            List<Throwable> failures = runAtOnce(tasks);

            assertThat(failures)
                    .filteredOn(failure -> failure != null)
                    .allSatisfy(failure -> assertThat(failure).isInstanceOf(QueueActionNotAllowedException.class));
            for (long activityId : activities) {
                assertThat(count("SELECT count(*) FROM queue_play WHERE activity_id = " + activityId))
                        .as("plays recorded on activity %d", activityId)
                        .isEqualTo(1);
            }
            assertThat(count("SELECT count(*) FROM queue_entry")).isZero();
            queueFacade.startSession();
        }
    }

    /** Runs the tasks at the same moment; returns, per task, the exception it threw or null. */
    private static List<Throwable> runAtOnce(List<Callable<Object>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Object>> futures = new ArrayList<>();
        try (ExecutorService executor = Executors.newFixedThreadPool(tasks.size())) {
            for (Callable<Object> task : tasks) {
                futures.add(executor.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<Throwable> failures = new ArrayList<>();
            for (Future<Object> future : futures) {
                try {
                    future.get();
                    failures.add(null);
                } catch (ExecutionException e) {
                    failures.add(e.getCause());
                }
            }
            return failures;
        }
    }

    private long activity(String name, int capacity) {
        return queueFacade
                .createActivity(
                        ActivityBuilder.builder().name(name).capacity(capacity).build())
                .id();
    }

    private long user(String username) {
        return userService
                .registerPlayer(UserRegistrationBuilder.builder()
                        .username(username)
                        .password("player-password")
                        .build())
                .id();
    }

    private int count(String sql) {
        return jdbcTemplate.queryForObject(sql, Integer.class);
    }
}
