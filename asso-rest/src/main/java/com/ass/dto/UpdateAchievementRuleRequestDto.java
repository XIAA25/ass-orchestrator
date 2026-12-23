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

        @Schema(description = "On which activities it counts; only for CYCLES and TOTAL_HOURS, else null")
        AchievementScope scope,

        @Schema(description = "Only for the scope ONE_ACTIVITY")
        Long activityId,

        // Boolean, not boolean: a missing choice is a validation error, never "permanent".
        @NotNull
        @Schema(
                description =
                        "Counts since the last prestige, unlockable once per run; never for TIMES_PRESTIGED and GIVEN_BY_ADMIN")
        Boolean resetsAfterPrestige,

        @NotNull @Schema(description = "Only who has it sees what it is; never together with resetsAfterPrestige")
        Boolean secret,

        @NotNull
        @Schema(description = "1-20 levels, each reaching a different number; for GIVEN_BY_ADMIN one, reaching 1")
        List<@NotNull @Valid AchievementLevelDto> levels,

        @NotNull Boolean enabled) {}
