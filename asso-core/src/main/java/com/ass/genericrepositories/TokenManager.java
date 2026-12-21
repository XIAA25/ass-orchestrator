package com.ass.genericrepositories;

import com.ass.domain.authentication.IssuedTokens;
import java.util.Optional;

/** Issues and validates the signed authentication tokens. Implemented in asso-security. */
public interface TokenManager {

    IssuedTokens issue(long userId);

    /** The user id carried by a valid, unexpired access token; empty for anything else. */
    Optional<Long> resolveAccessToken(String token);

    /** The user id carried by a valid, unexpired refresh token; empty for anything else. */
    Optional<Long> resolveRefreshToken(String token);
}
