package com.ass.domain.events;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A player was offered a turn and has {@code secondsToAccept} to accept it. Not published for a player whose own
 * join got them the turn at once: they are looking at the page.
 */
@RecordBuilder
public record TurnOffered(long userId, String activityName, long secondsToAccept) {}
