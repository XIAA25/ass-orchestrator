package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@RecordBuilder
public record PasswordResetCodeDto(
        @Schema(example = "K7QM-3XRT", description = "Works once. Cannot be shown again")
        String code,

        Instant expiresAt) {

    // The generated toString would print the code.
    @Override
    public String toString() {
        return "PasswordResetCodeDto[code=(hidden), expiresAt=" + expiresAt + "]";
    }
}
