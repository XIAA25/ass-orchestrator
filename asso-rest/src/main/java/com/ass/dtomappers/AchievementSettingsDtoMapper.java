package com.ass.dtomappers;

import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsBuilder;
import com.ass.domain.achievement.AchievementSettingsOverview;
import com.ass.dto.AchievementSettingsDto;
import com.ass.dto.AchievementSettingsDtoBuilder;
import com.ass.dto.UpdateAchievementSettingsRequestDto;
import org.springframework.stereotype.Component;

@Component
public class AchievementSettingsDtoMapper {

    public AchievementSettingsDto toDto(AchievementSettingsOverview achievementSettingsOverview) {
        AchievementSettings achievementSettings = achievementSettingsOverview.achievementSettings();
        return AchievementSettingsDtoBuilder.builder()
                .prestigeThreshold(achievementSettings.prestigeThreshold())
                .prestigeReward(achievementSettings.prestigeReward())
                .offeredPerRun(achievementSettingsOverview.offeredPerRun())
                .build();
    }

    public AchievementSettings toDomain(UpdateAchievementSettingsRequestDto updateAchievementSettingsRequestDto) {
        return AchievementSettingsBuilder.builder()
                .prestigeThreshold(updateAchievementSettingsRequestDto.prestigeThreshold())
                .prestigeReward(updateAchievementSettingsRequestDto.prestigeReward())
                .build();
    }
}
