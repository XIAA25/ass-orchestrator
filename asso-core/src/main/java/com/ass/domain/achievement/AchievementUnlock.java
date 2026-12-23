package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * An achievement a player has.
 *
 * @param id null while it is not stored yet; a later unlock has a higher one
 * @param levelId null only in a preview, for a level that is not stored yet
 * @param activityId the activity it is on; null when the rule is not about one activity at a time
 * @param run null for a permanent achievement; else how many times the player had prestiged when they unlocked it
 * @param reward what it paid, whatever the level pays now
 */
@RecordBuilder
public record AchievementUnlock(
        Long id, long userId, Long levelId, Long activityId, Integer run, int reward, Instant unlockedAt) {}
