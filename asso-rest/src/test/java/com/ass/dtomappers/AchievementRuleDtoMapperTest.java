package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementRuleOverviewBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.dto.AchievementLevelDto;
import com.ass.dto.AchievementLevelDtoBuilder;
import com.ass.dto.AchievementRuleDtoBuilder;
import com.ass.dto.CreateAchievementRuleRequestDtoBuilder;
import com.ass.dto.UpdateAchievementRuleRequestDtoBuilder;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AchievementRuleDtoMapperTest {

    private static final List<AchievementLevelDto> LEVEL_DTOS = List.of(
            AchievementLevelDtoBuilder.builder().threshold(3).reward(200).build());

    @InjectMocks
    private AchievementRuleDtoMapper achievementRuleDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(achievementRuleDtoMapper.toDto(AchievementRuleOverviewBuilder.builder()
                        .achievementRule(rule(4L, false))
                        .unlockedThresholds(List.of(3))
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(AchievementRuleDtoBuilder.builder()
                        .id(4L)
                        .name("Veteran")
                        .statistic(AchievementStatistic.CYCLES)
                        .scope(AchievementScope.ONE_ACTIVITY)
                        .activityId(7L)
                        .resetsAfterPrestige(true)
                        .secret(true)
                        .levels(LEVEL_DTOS)
                        .enabled(false)
                        .unlockedThresholds(List.of(3))
                        .build());
    }

    @Test
    void aNewRuleHasNoIdAndStartsOn() {
        assertThat(achievementRuleDtoMapper.toDomain(CreateAchievementRuleRequestDtoBuilder.builder()
                        .name("Veteran")
                        .statistic(AchievementStatistic.CYCLES)
                        .scope(AchievementScope.ONE_ACTIVITY)
                        .activityId(7L)
                        .resetsAfterPrestige(true)
                        .secret(true)
                        .levels(LEVEL_DTOS)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(rule(null, true));
    }

    @Test
    void anUpdateTakesTheIdFromThePathAndCopiesEveryField() {
        assertThat(achievementRuleDtoMapper.toDomain(
                        4L,
                        UpdateAchievementRuleRequestDtoBuilder.builder()
                                .name("Veteran")
                                .statistic(AchievementStatistic.CYCLES)
                                .scope(AchievementScope.ONE_ACTIVITY)
                                .activityId(7L)
                                .resetsAfterPrestige(true)
                                .secret(true)
                                .levels(LEVEL_DTOS)
                                .enabled(false)
                                .build()))
                .usingRecursiveComparison()
                .isEqualTo(rule(4L, false));
    }

    private static AchievementRule rule(Long id, boolean enabled) {
        return AchievementRuleBuilder.builder()
                .id(id)
                .name("Veteran")
                .statistic(AchievementStatistic.CYCLES)
                .scope(AchievementScope.ONE_ACTIVITY)
                .activityId(7L)
                .resetsAfterPrestige(true)
                .secret(true)
                .levels(List.of(AchievementLevelBuilder.builder()
                        .threshold(3)
                        .reward(200)
                        .build()))
                .enabled(enabled)
                .build();
    }
}
