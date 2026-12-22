package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record ResetPasswordRequestDto(
        @NotNull @Schema(example = "player1") String username,

        @NotNull @Schema(example = "K7QM-3XRT", description = "From the admin. Case, spaces and dashes do not matter")
        String code,

        @NotNull @Schema(example = "battery-staple", description = "At least 8 characters, at most 72 bytes")
        String newPassword) {

    // The generated toString would print the code and the password.
    @Override
    public String toString() {
        return "ResetPasswordRequestDto[username=" + username + ", (hidden)]";
    }
}
