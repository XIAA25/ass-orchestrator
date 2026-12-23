package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record UpdateQueueSettingsRequestDto(
        @NotNull @Schema(example = "120", description = "Seconds to accept a turn offer, 30-600")
        Integer turnOfferSeconds,

        @NotNull
        @Schema(
                example = "30",
                description = "Seconds to accept an offer while playing elsewhere, 10-300, at most turnOfferSeconds")
        Integer crossActivityTurnOfferSeconds,

        @NotNull @Schema(example = "10", description = "Courtesy cooldown in seconds, 0-300 (0: off)")
        Integer courtesyCooldownSeconds,

        @NotNull @Schema(example = "1", description = "Maximum catch-up in cycles, 0-10 (0: no catching up)")
        Integer maxCatchUpCycles,

        @NotNull
        @Schema(example = "100", description = "What a cycle pays on an activity without its own amount, 0-1000000")
        Integer coinsPerCycle) {}
