package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Username and password rules live in core (UserService); @NotNull only rejects missing fields early.
@RecordBuilder
public record RegistrationRequestDto(
        @NotNull @Schema(example = "player1", description = "3-32 characters: letters, digits, '_', '-' or '.'")
        String username,

        @NotNull @Schema(example = "correct-horse", description = "At least 8 characters, at most 72 bytes")
        String password,
        // Boolean, not boolean: the player must state both choices. Jackson 3 would also reject a missing
        // primitive with an unhelpful "Failed to read request" instead of a validation error.
        @NotNull @Schema(example = "true", description = "Take part in the gacha")
        Boolean gachaOptIn,

        @NotNull @Schema(example = "true", description = "Take part in the achievements")
        Boolean achievementsOptIn) {

    // The generated toString would print the password.
    @Override
    public String toString() {
        return "RegistrationRequestDto[username=" + username + ", password=(hidden), gachaOptIn=" + gachaOptIn
                + ", achievementsOptIn=" + achievementsOptIn + "]";
    }
}
