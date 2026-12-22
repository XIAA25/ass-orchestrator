package com.ass.domain.user;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** @param bannedAt when an admin banned them, or null */
@RecordBuilder
public record User(Long id, String username, Role role, boolean metaGameOptIn, Instant bannedAt) {

    public boolean isBanned() {
        return bannedAt != null;
    }
}
