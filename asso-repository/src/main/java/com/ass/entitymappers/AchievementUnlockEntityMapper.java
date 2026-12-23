package com.ass.entitymappers;

import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.AchievementUnlockBuilder;
import com.ass.entities.AchievementUnlockEntity;
import org.springframework.stereotype.Component;

@Component
public class AchievementUnlockEntityMapper {

    public AchievementUnlockEntity toEntity(AchievementUnlock achievementUnlock) {
        return AchievementUnlockEntity.builder()
                .userId(achievementUnlock.userId())
                .levelId(achievementUnlock.levelId())
                .activityId(achievementUnlock.activityId())
                .run(achievementUnlock.run())
                .reward(achievementUnlock.reward())
                .unlockedAt(achievementUnlock.unlockedAt())
                .build();
    }

    public AchievementUnlock toDomain(AchievementUnlockEntity achievementUnlockEntity) {
        return AchievementUnlockBuilder.builder()
                .id(achievementUnlockEntity.getId())
                .userId(achievementUnlockEntity.getUserId())
                .levelId(achievementUnlockEntity.getLevelId())
                .activityId(achievementUnlockEntity.getActivityId())
                .run(achievementUnlockEntity.getRun())
                .reward(achievementUnlockEntity.getReward())
                .unlockedAt(achievementUnlockEntity.getUnlockedAt())
                .build();
    }
}
