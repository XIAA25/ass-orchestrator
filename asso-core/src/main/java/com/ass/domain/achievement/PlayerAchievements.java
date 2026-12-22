package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** Everything on a player's own achievements page. */
@RecordBuilder
public record PlayerAchievements(long balance, PrestigeProgress prestige, List<AchievementProgress> achievements) {}
