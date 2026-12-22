package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

@RecordBuilder
public record UpdateDiscordSettingsRequestDto(
        @Schema(example = "123456789012345678", description = "15 to 25 digits; null turns the messages off")
        String discordUserId) {}
