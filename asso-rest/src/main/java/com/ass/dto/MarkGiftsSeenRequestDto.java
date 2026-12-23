package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import jakarta.validation.constraints.NotNull;

/** @param lastGiftId the newest gift the notice showed; it and every earlier one are marked */
@RecordBuilder
public record MarkGiftsSeenRequestDto(@NotNull Long lastGiftId) {}
