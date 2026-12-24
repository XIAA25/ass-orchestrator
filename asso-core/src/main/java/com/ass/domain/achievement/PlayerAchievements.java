package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;
import java.util.List;

/**
 * Everything on a player's own achievements page.
 *
 * @param secretsLeft how many secret achievements they can still unlock: all they may know about them
 */
@RecordBuilder
public record PlayerAchievements(
        BigDecimal balance, PrestigeProgress prestige, List<AchievementProgress> achievements, int secretsLeft) {}
