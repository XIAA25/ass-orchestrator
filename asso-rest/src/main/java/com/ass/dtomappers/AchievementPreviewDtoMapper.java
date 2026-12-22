package com.ass.dtomappers;

import com.ass.domain.achievement.AchievementPreview;
import com.ass.dto.AchievementPreviewDto;
import com.ass.dto.AchievementPreviewDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class AchievementPreviewDtoMapper {

    public AchievementPreviewDto toDto(AchievementPreview achievementPreview) {
        return AchievementPreviewDtoBuilder.builder()
                .achievements(achievementPreview.achievements())
                .players(achievementPreview.players())
                .reward(achievementPreview.reward())
                .build();
    }
}
