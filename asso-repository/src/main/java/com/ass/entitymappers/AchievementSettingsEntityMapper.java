package com.ass.entitymappers;

import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsBuilder;
import com.ass.entities.AchievementSettingsEntity;
import org.springframework.stereotype.Component;

@Component
public class AchievementSettingsEntityMapper {

    public AchievementSettings toDomain(AchievementSettingsEntity achievementSettingsEntity) {
        return AchievementSettingsBuilder.builder()
                .prestigeThreshold(achievementSettingsEntity.getPrestigeThreshold())
                .prestigeReward(achievementSettingsEntity.getPrestigeReward())
                .build();
    }

    /** Copies every field onto a new or loaded row, keeping its id and timestamps. */
    public void copyToEntity(
            AchievementSettings achievementSettings, AchievementSettingsEntity achievementSettingsEntity) {
        achievementSettingsEntity.setPrestigeThreshold(achievementSettings.prestigeThreshold());
        achievementSettingsEntity.setPrestigeReward(achievementSettings.prestigeReward());
    }
}
