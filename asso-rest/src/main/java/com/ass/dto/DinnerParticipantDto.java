package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

@RecordBuilder
public record DinnerParticipantDto(
        long userId,
        String username,
        @Schema(description = "Favourite first") List<Long> choiceIds,
        boolean optedOut,
        Long orderRestaurantId,
        String orderText) {}
