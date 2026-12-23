package com.ass.dtomappers;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.dto.AchievementLevelDto;
import com.ass.dto.AchievementLevelDtoBuilder;
import com.ass.dto.AchievementRuleDto;
import com.ass.dto.AchievementRuleDtoBuilder;
import com.ass.dto.CreateAchievementRuleRequestDto;
import com.ass.dto.UpdateAchievementRuleRequestDto;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class AchievementRuleDtoMapper {

    public AchievementRuleDto toDto(AchievementRuleOverview achievementRuleOverview) {
        AchievementRule achievementRule = achievementRuleOverview.achievementRule();
        return AchievementRuleDtoBuilder.builder()
                .id(achievementRule.id())
                .name(achievementRule.name())
                .statistic(achievementRule.statistic())
                .scope(achievementRule.scope())
                .activityId(achievementRule.activityId())
                .resetsAfterPrestige(achievementRule.resetsAfterPrestige())
                .secret(achievementRule.secret())
                .levels(achievementRule.levels().stream()
                        .map(level -> AchievementLevelDtoBuilder.builder()
                                .threshold(level.threshold())
                                .reward(level.reward())
                                .build())
                        .toList())
                .enabled(achievementRule.enabled())
                .unlockedThresholds(achievementRuleOverview.unlockedThresholds())
                .build();
    }

    /** A new rule starts on. */
    public AchievementRule toDomain(CreateAchievementRuleRequestDto createAchievementRuleRequestDto) {
        return AchievementRuleBuilder.builder()
                .name(createAchievementRuleRequestDto.name())
                .statistic(createAchievementRuleRequestDto.statistic())
                .scope(createAchievementRuleRequestDto.scope())
                .activityId(createAchievementRuleRequestDto.activityId())
                .resetsAfterPrestige(createAchievementRuleRequestDto.resetsAfterPrestige())
                .secret(createAchievementRuleRequestDto.secret())
                .levels(toLevels(createAchievementRuleRequestDto.levels()))
                .enabled(true)
                .build();
    }

    public AchievementRule toDomain(long id, UpdateAchievementRuleRequestDto updateAchievementRuleRequestDto) {
        return AchievementRuleBuilder.builder()
                .id(id)
                .name(updateAchievementRuleRequestDto.name())
                .statistic(updateAchievementRuleRequestDto.statistic())
                .scope(updateAchievementRuleRequestDto.scope())
                .activityId(updateAchievementRuleRequestDto.activityId())
                .resetsAfterPrestige(updateAchievementRuleRequestDto.resetsAfterPrestige())
                .secret(updateAchievementRuleRequestDto.secret())
                .levels(toLevels(updateAchievementRuleRequestDto.levels()))
                .enabled(updateAchievementRuleRequestDto.enabled())
                .build();
    }

    private static List<AchievementLevel> toLevels(List<AchievementLevelDto> achievementLevelDtos) {
        return achievementLevelDtos.stream()
                .map(level -> AchievementLevelBuilder.builder()
                        .threshold(level.threshold())
                        .reward(level.reward())
                        .build())
                .toList();
    }
}
