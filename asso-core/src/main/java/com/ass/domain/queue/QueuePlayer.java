package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * A player as shown in a queue. {@code playStartedAt} is set while playing, {@code offerExpiresAt} while offered.
 *
 * @param cycles the player's counted plays on this activity in the running session
 * @param forgivenCycles cycles added because they joined too far behind (see {@link FairnessCredit}); their place
 *     in the queue was decided with {@code cycles + forgivenCycles}
 * @param catchUps how many times in this session they joined in front of someone because of a lower fairness count
 * @param prioritized the admin moved them to the front for their next turn
 */
@RecordBuilder
public record QueuePlayer(
        long userId,
        String username,
        int skipCount,
        Instant offerExpiresAt,
        Instant playStartedAt,
        int cycles,
        int forgivenCycles,
        int catchUps,
        boolean prioritized) {}
