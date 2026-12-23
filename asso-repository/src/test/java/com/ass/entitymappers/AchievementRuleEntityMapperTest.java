package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.entities.AchievementLevelEntity;
import com.ass.entities.AchievementRuleEntity;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AchievementRuleEntityMapperTest {

    @InjectMocks
    private AchievementRuleEntityMapper achievementRuleEntityMapper;

    @Test
    void everyFieldSurvivesTheRoundTrip() {
        AchievementRule achievementRule = AchievementRuleBuilder.builder()
                .id(4L)
                .name("Veteran")
                .statistic(AchievementStatistic.TOTAL_HOURS)
                .scope(AchievementScope.ONE_ACTIVITY)
                .activityId(7L)
                .resetsAfterPrestige(true)
                .secret(true)
                .levels(List.of(AchievementLevelBuilder.builder()
                        .id(9L)
                        .threshold(1000)
                        .reward(5000)
                        .build()))
                .enabled(true)
                .build();
        AchievementRuleEntity achievementRuleEntity = new AchievementRuleEntity();
        achievementRuleEntity.setId(4L);

        achievementRuleEntityMapper.copyToEntity(achievementRule, achievementRuleEntity);

        AchievementLevelEntity achievementLevelEntity = AchievementLevelEntity.builder()
                .ruleId(4)
                .threshold(1000)
                .reward(5000)
                .build();
        achievementLevelEntity.setId(9L);

        assertThat(achievementRuleEntityMapper.toDomain(achievementRuleEntity, List.of(achievementLevelEntity)))
                .usingRecursiveComparison()
                .isEqualTo(achievementRule);
    }
}
