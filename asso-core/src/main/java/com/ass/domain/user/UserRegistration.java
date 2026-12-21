package com.ass.domain.user;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record UserRegistration(String username, String password, boolean gachaOptIn, boolean achievementsOptIn) {

    // A record's generated toString prints every component; the raw password must never reach a log.
    @Override
    public String toString() {
        return "UserRegistration[username=" + username + ", password=(hidden), gachaOptIn=" + gachaOptIn
                + ", achievementsOptIn=" + achievementsOptIn + "]";
    }
}
