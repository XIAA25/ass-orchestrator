package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@RecordBuilder
public record DinnerDto(
        Instant now,

        @Schema(description = "Null when there is no poll to show")
        DinnerPollDto poll) {}
