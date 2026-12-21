package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record LoginRequestDto(
        @NotNull @Schema(example = "player1") String username,
        @NotNull @Schema(example = "correct-horse") String password) {

    // The generated toString would print the password.
    @Override
    public String toString() {
        return "LoginRequestDto[username=" + username + ", password=(hidden)]";
    }
}
