package com.ass.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** @param playerAddress empty or null to remove it */
public record UpdatePlayerAddressRequestDto(
        @Schema(example = "http://192.168.1.20", description = "Where players open the dashboard")
        String playerAddress) {}
