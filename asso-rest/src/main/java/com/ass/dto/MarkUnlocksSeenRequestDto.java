package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import jakarta.validation.constraints.NotNull;

/** @param lastUnlockId the newest unlock the notice showed; it and every earlier one are marked */
@RecordBuilder
public record MarkUnlocksSeenRequestDto(@NotNull Long lastUnlockId) {}
