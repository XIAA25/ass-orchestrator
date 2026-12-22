package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

@RecordBuilder
public record DiscordSettingsDto(
        @Schema(description = "Whether this arcade has a Discord bot; without one, no messages are sent")
        boolean available,

        @Schema(example = "123456789012345678", description = "The user's own Discord user id; null: no messages")
        String discordUserId) {}
