package com.ass.domain.authentication;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** A new code as the admin sees it, once: only its hash is stored. */
@RecordBuilder
public record PasswordResetCode(String code, Instant expiresAt) {

    // The generated toString would print the code.
    @Override
    public String toString() {
        return "PasswordResetCode[code=(hidden), expiresAt=" + expiresAt + "]";
    }
}
