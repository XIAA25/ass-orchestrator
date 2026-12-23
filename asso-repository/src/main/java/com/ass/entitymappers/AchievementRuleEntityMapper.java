package com.ass.entitymappers;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.entities.AchievementLevelEntity;
import com.ass.entities.AchievementRuleEntity;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AchievementRuleEntityMapper {

    public AchievementRule toDomain(
            AchievementRuleEntity achievementRuleEntity, List<AchievementLevelEntity> achievementLevelEntities) {
        return AchievementRuleBuilder.builder()
                .id(achievementRuleEntity.getId())
                .name(achievementRuleEntity.getName())
                .statistic(achievementRuleEntity.getStatistic())
                .scope(achievementRuleEntity.getScope())
                .activityId(achievementRuleEntity.getActivityId())
                .resetsAfterPrestige(achievementRuleEntity.isResetsAfterPrestige())
                .secret(achievementRuleEntity.isSecret())
                .levels(achievementLevelEntities.stream()
                        .map(AchievementRuleEntityMapper::toLevel)
                        .toList())
                .enabled(achievementRuleEntity.isEnabled())
                .build();
    }

    /** Copies every field but the levels, which are rows of their own, keeping the id and timestamps. */
    public void copyToEntity(AchievementRule achievementRule, AchievementRuleEntity achievementRuleEntity) {
        achievementRuleEntity.setName(achievementRule.name());
        achievementRuleEntity.setStatistic(achievementRule.statistic());
        achievementRuleEntity.setScope(achievementRule.scope());
        achievementRuleEntity.setActivityId(achievementRule.activityId());
        achievementRuleEntity.setResetsAfterPrestige(achievementRule.resetsAfterPrestige());
        achievementRuleEntity.setSecret(achievementRule.secret());
        achievementRuleEntity.setEnabled(achievementRule.enabled());
    }

    private static AchievementLevel toLevel(AchievementLevelEntity achievementLevelEntity) {
        return AchievementLevelBuilder.builder()
                .id(achievementLevelEntity.getId())
                .threshold(achievementLevelEntity.getThreshold())
                .reward(achievementLevelEntity.getReward())
                .build();
    }
}
