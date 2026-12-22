package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * One time a player prestiged: it ended their run and started the next one.
 *
 * @param reward what it paid, whatever the settings say now
 */
@RecordBuilder
public record Prestige(long userId, int reward, Instant prestigedAt) {}
