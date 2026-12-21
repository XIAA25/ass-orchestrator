package com.ass.genericrepositories;

import com.ass.domain.authentication.IssuedTokens;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Optional;

/**
 * Writes and reads the authentication cookies. Declared in core and implemented in asso-security,
 * as in the reference project, so that controllers in asso-rest never depend on asso-security.
 */
public interface AuthenticationCookieManager {

    void writeAuthenticationCookies(IssuedTokens tokens, HttpServletResponse response);

    void clearAuthenticationCookies(HttpServletResponse response);

    Optional<String> readRefreshToken(HttpServletRequest request);
}
