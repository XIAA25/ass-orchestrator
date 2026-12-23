package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

@RecordBuilder
public record QueueSettingsDto(
        @Schema(example = "120", description = "Seconds to accept a turn offer")
        int turnOfferSeconds,

        @Schema(example = "30", description = "Seconds to accept an offer while playing on another activity")
        int crossActivityTurnOfferSeconds,

        @Schema(example = "10", description = "Seconds before rejoining an activity nobody was waiting for; 0: off")
        int courtesyCooldownSeconds,

        @Schema(example = "1", description = "The fair queue's maximum catch-up, in cycles; 0: no catching up")
        int maxCatchUpCycles,

        @Schema(example = "100", description = "What a cycle pays on an activity without its own amount")
        int coinsPerCycle) {}
