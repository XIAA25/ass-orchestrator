package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * {@code playStartedAt} is set while playing, {@code offerExpiresAt} while holding a turn offer.
 *
 * @param cycles counted plays on this activity in the running session
 * @param forgivenCycles cycles added because the player joined too far behind; their place was decided with
 *     {@code cycles + forgivenCycles}
 * @param catchUps times this session the player joined in front of someone because of a lower fairness count
 * @param prioritized the admin moved the player to the front for their next turn
 */
@RecordBuilder
public record QueuePlayerDto(
        long userId,
        String username,
        int skipCount,
        Instant offerExpiresAt,
        Instant playStartedAt,
        int cycles,
        int forgivenCycles,
        int catchUps,
        boolean prioritized) {}
