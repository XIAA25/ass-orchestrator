package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * What the fair queue remembers about one player on one activity during one session, besides their cycles.
 *
 * @param forgivenCycles cycles added when the player joined more than the maximum catch-up behind the activity's
 *     pace (the highest fairness count any player reached on it this session). Their fairness count is
 *     {@code cycles + forgivenCycles}; it only goes up
 * @param catchUps how many times the player joined in front of someone because their fairness count was lower.
 *     Shown to players; the queue never uses it
 */
@RecordBuilder
public record FairnessCredit(long userId, int forgivenCycles, int catchUps) {}
