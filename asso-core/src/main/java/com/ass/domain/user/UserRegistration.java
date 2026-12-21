package com.ass.domain.user;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record UserRegistration(String username, String password, boolean metaGameOptIn) {

    // A record's generated toString prints every component; the raw password must never reach a log.
    @Override
    public String toString() {
        return "UserRegistration[username=" + username + ", password=(hidden), metaGameOptIn=" + metaGameOptIn + "]";
    }
}
