# ADR-007 — One lock for all queue changes

- Status: Accepted
- Date: 2026-12-21
- Product side: [queue](../../../docs/product/queue.md)

## Context

- Queue state (who waits, who holds a turn offer, who plays) is changed by many phones at the same time,
  by a background task that expires turn offers, and by admins editing activities (switching one off
  ends its plays; changing its capacity changes who gets a seat).
- Several rules span **more than one activity**: a player holds at most one turn offer and plays on
  at most one activity at a time; accepting an offer while playing elsewhere ends that play (switch);
  freeing a player can give them a seat elsewhere. A lock per activity row therefore cannot protect these
  rules: two activities could offer a seat to the same player at the same instant.
- The scale is small: one arcade, a few dozen players, a few queue actions per second at most.
- Guillaume asked for a lock that is 100% correct and not over-engineered.

## Decision

- **One lock for every queue change:** a PostgreSQL transaction-level advisory lock on one fixed key
  (`SELECT 1 FROM pg_advisory_xact_lock(7301001)`, behind `QueueEntryCoreRepository.lockAllQueues()`).
  It blocks until no other transaction holds it and is released automatically when the transaction
  commits or rolls back. Taking it again within the same transaction does not block.
- **It is the first database call** of every transaction that changes queue state: the queue actions in
  `QueueService`, the expiry of a turn offer, and `QueueFacadeImpl.updateActivity`. Because PostgreSQL's
  default isolation (READ COMMITTED) gives each statement a fresh snapshot, everything read after the
  lock includes all changes of the previous lock holder. Nothing may be read before it, since that data
  could be stale.
- **Reads that change nothing** (the queue view, the activity list) do not take the lock.
- **One expired turn offer per transaction:** the expiry task handles offers one at a time, each exactly
  like a player's own skip.

## Alternatives considered

- **Row lock per activity** (`SELECT … FOR UPDATE`). Does not protect the cross-activity rules. Locking
  several activity rows in a consistent order would, but adds ordering rules and deadlock risk for no gain
  at this scale.
- **Optimistic versioning (`@Version`) with retries.** Every action would need retry logic, and a conflict
  between two activities touching the same player is still not detected by versioning one row.
- **SERIALIZABLE isolation.** Correct, but every transaction can fail with a serialization error and must
  be retried. More code paths than one lock.
- **A Java lock (`synchronized`).** Only works with exactly one backend instance, and does not combine
  with the database transaction (the lock could be released before the commit).

## Consequences

- Queue changes run strictly one after another. At a few actions per second this is invisible. The 2026-12-21 Docker
  end-to-end stress run handled 10,000 requests from 40 simulated players at about 230 per second, with
  no errors.
- **Evidence the lock is needed and works** (step 2b, 2026-12-21). With `lockAllQueues()` temporarily
  turned into a no-op, every concurrency test and the stress test failed:
  - 8 players were offered the only seat of a one-seat activity;
  - one player was offered seats on two activities at once;
  - a play ended twice, once by `done` and once by a simultaneous switch to another activity (re-run
    after the cross-activity switch was added);
  - Hibernate reported rows changed by another transaction, and PostgreSQL detected a deadlock.

  With the lock, the same tests passed on every run.
- Guarded by `QueueConcurrencyIntegrationTest`, `QueueLockStressIntegrationTest` (random concurrent
  actions with invariant checks during the run) and a unit test asserting that `updateActivity` locks
  before its first read.
- The key 7301001 is reserved for queues. Any other advisory lock in this database must use a different
  key.
- **The global pause uses the same lock** (step 2c, 2026-12-21). Every queue-changing action checks
  the pause right after taking the lock (`QueueService.lockQueuesWhileRunning()`), so once `pause()` has
  committed, no queue change can commit anymore. Without the lock, 9 joins that had checked "not paused"
  committed after the pause had taken effect (`noQueueChangeCommitsAfterAPauseHasTakenEffect`). Resume
  shifts every timer with bulk updates under the same lock.
- Admin queue actions (kick, add, set-playing) take the lock too. Without it, an admin kick racing the
  player's own done ended the same play twice.
- **Sessions use the same lock** (step 3a, 2026-12-21). Ending a session kicks everyone and empties every
  queue in one transaction. Without the lock, 9 joins committed after the session had ended, and plays
  racing the end were recorded twice (once by `done`, once by the end).
