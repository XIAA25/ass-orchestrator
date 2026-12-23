package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Full replacement of the editable fields, including on/off. Value rules live in asso-queue.
@RecordBuilder
public record UpdateActivityRequestDto(
        @NotNull @Schema(example = "maimai", description = "Display name, 1-50 characters, unique ignoring case")
        String name,

        @NotNull @Schema(example = "2", description = "Players at the same time, 1-100")
        Integer capacity,

        @NotNull @Schema(example = "60", description = "Seconds a turn must last before it counts as a cycle, 0-3600")
        Integer minimumCycleSeconds,

        @Schema(example = "500", description = "What a counted cycle pays, 0-1000000; without it, the default")
        Integer coinsPerCycle,

        @NotNull @Schema(example = "true", description = "On: visible to players. Off: hidden")
        Boolean enabled) {}
