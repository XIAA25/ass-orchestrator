package com.ass.domain.user;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * @param bannedAt when an admin banned them, or null
 * @param lastSeenAt when they last had the page open, to about a minute, or null
 */
@RecordBuilder
public record User(Long id, String username, Role role, boolean metaGameOptIn, Instant bannedAt, Instant lastSeenAt) {

    public boolean isBanned() {
        return bannedAt != null;
    }
}
