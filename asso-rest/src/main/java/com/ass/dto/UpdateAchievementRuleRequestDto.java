package com.ass.dto;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

// Full replacement, including on/off. Value rules live in asso-achievements.
@RecordBuilder
public record UpdateAchievementRuleRequestDto(
        @NotNull @Schema(description = "1-80 characters") String name,

        @NotNull AchievementStatistic statistic,

        @Schema(description = "On which activities it counts; null for DIFFERENT_ACTIVITIES")
        AchievementScope scope,

        @Schema(description = "Only for the scope ONE_ACTIVITY")
        Long activityId,

        @NotNull @Schema(description = "1-20 levels, each reaching a different number")
        List<@NotNull @Valid AchievementLevelDto> levels,

        @NotNull Boolean enabled) {}
