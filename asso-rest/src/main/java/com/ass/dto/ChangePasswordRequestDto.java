package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record ChangePasswordRequestDto(
        @NotNull @Schema(example = "correct-horse") String currentPassword,

        @NotNull @Schema(example = "battery-staple", description = "At least 8 characters, at most 72 bytes")
        String newPassword) {

    // The generated toString would print the passwords.
    @Override
    public String toString() {
        return "ChangePasswordRequestDto[(hidden)]";
    }
}
