package com.ass.genericrepositories;

import com.ass.domain.achievement.AchievementSettings;

/** The achievement settings: exactly one row, created by the migration with the defaults. */
public interface AchievementSettingsCoreRepository {

    AchievementSettings find();

    AchievementSettings save(AchievementSettings achievementSettings);
}
