package com.ass.security;

import com.ass.domain.authentication.IssuedTokens;
import com.ass.genericrepositories.AuthenticationCookieManager;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;

/**
 * Cookie flags are adapted for a LAN (ADR-006): SameSite=Lax instead of None, and Secure only when
 * COOKIE_SECURE=true, because browsers drop Secure cookies on plain-HTTP installations.
 */
@Component
public class AuthenticationCookieManagerImpl implements AuthenticationCookieManager {

    static final String ACCESS_TOKEN_COOKIE = "access_token";
    static final String REFRESH_TOKEN_COOKIE = "refresh_token";
    static final String ACCESS_TOKEN_PATH = "/";
    // The refresh token is only ever sent to the authentication endpoints.
    static final String REFRESH_TOKEN_PATH = "/api/authentication";

    @Value("${ass.security.cookie-secure:false}")
    private boolean cookieSecure;

    @Autowired
    private Clock clock;

    @Override
    public void writeAuthenticationCookies(IssuedTokens tokens, HttpServletResponse response) {
        Instant now = clock.instant();
        addCookie(
                response,
                ACCESS_TOKEN_COOKIE,
                tokens.accessToken(),
                ACCESS_TOKEN_PATH,
                Duration.between(now, tokens.accessTokenExpiresAt()));
        addCookie(
                response,
                REFRESH_TOKEN_COOKIE,
                tokens.refreshToken(),
                REFRESH_TOKEN_PATH,
                Duration.between(now, tokens.refreshTokenExpiresAt()));
    }

    @Override
    public void clearAuthenticationCookies(HttpServletResponse response) {
        addCookie(response, ACCESS_TOKEN_COOKIE, "", ACCESS_TOKEN_PATH, Duration.ZERO);
        addCookie(response, REFRESH_TOKEN_COOKIE, "", REFRESH_TOKEN_PATH, Duration.ZERO);
    }

    @Override
    public Optional<String> readRefreshToken(HttpServletRequest request) {
        return readCookie(request, REFRESH_TOKEN_COOKIE);
    }

    /** Used by {@link TokenAuthenticationFilter}; not part of the core port because only this module reads it. */
    public Optional<String> readAccessToken(HttpServletRequest request) {
        return readCookie(request, ACCESS_TOKEN_COOKIE);
    }

    private void addCookie(HttpServletResponse response, String name, String value, String path, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(name, value)
                .httpOnly(true)
                .secure(cookieSecure)
                .sameSite("Lax")
                .path(path)
                .maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private static Optional<String> readCookie(HttpServletRequest request, String name) {
        Cookie cookie = WebUtils.getCookie(request, name);
        return Optional.ofNullable(cookie).map(Cookie::getValue);
    }
}
