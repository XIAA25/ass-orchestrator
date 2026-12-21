package com.ass.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.authentication.IssuedTokens;
import com.ass.domain.authentication.IssuedTokensBuilder;
import jakarta.servlet.http.Cookie;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockCookie;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

class AuthenticationCookieManagerImplTest {

    private static final Instant NOW = Instant.parse("2026-12-21T20:00:00Z");
    private static final IssuedTokens TOKENS = IssuedTokensBuilder.builder()
            .accessToken("access")
            .accessTokenExpiresAt(NOW.plus(Duration.ofMinutes(15)))
            .refreshToken("refresh")
            .refreshTokenExpiresAt(NOW.plus(Duration.ofDays(30)))
            .build();

    @Test
    void writesHttpOnlyLaxCookiesScopedToTheirPathsWithoutSecureByDefault() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookieManager(false).writeAuthenticationCookies(TOKENS, response);

        MockCookie accessCookie = (MockCookie) response.getCookie("access_token");
        assertThat(accessCookie.getValue()).isEqualTo("access");
        assertThat(accessCookie.getPath()).isEqualTo("/");
        assertThat(accessCookie.getMaxAge()).isEqualTo(15 * 60);
        assertThat(accessCookie.isHttpOnly()).isTrue();
        assertThat(accessCookie.getSecure()).isFalse();
        assertThat(accessCookie.getSameSite()).isEqualTo("Lax");

        MockCookie refreshCookie = (MockCookie) response.getCookie("refresh_token");
        assertThat(refreshCookie.getValue()).isEqualTo("refresh");
        assertThat(refreshCookie.getPath()).isEqualTo("/api/authentication");
        assertThat(refreshCookie.getMaxAge()).isEqualTo(30 * 24 * 60 * 60);
        assertThat(refreshCookie.isHttpOnly()).isTrue();
        assertThat(refreshCookie.getSameSite()).isEqualTo("Lax");
    }

    @Test
    void marksCookiesSecureWhenConfigured() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookieManager(true).writeAuthenticationCookies(TOKENS, response);

        assertThat(response.getCookie("access_token").getSecure()).isTrue();
        assertThat(response.getCookie("refresh_token").getSecure()).isTrue();
    }

    @Test
    void clearingExpiresBothCookiesOnTheirPaths() {
        MockHttpServletResponse response = new MockHttpServletResponse();

        cookieManager(false).clearAuthenticationCookies(response);

        assertThat(response.getCookie("access_token").getMaxAge()).isZero();
        assertThat(response.getCookie("access_token").getPath()).isEqualTo("/");
        assertThat(response.getCookie("refresh_token").getMaxAge()).isZero();
        assertThat(response.getCookie("refresh_token").getPath()).isEqualTo("/api/authentication");
    }

    @Test
    void readsTokensFromTheirCookies() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setCookies(new Cookie("access_token", "access"), new Cookie("refresh_token", "refresh"));
        AuthenticationCookieManagerImpl authenticationCookieManager = cookieManager(false);

        assertThat(authenticationCookieManager.readAccessToken(request)).contains("access");
        assertThat(authenticationCookieManager.readRefreshToken(request)).contains("refresh");
        assertThat(authenticationCookieManager.readRefreshToken(new MockHttpServletRequest()))
                .isEmpty();
    }

    private static AuthenticationCookieManagerImpl cookieManager(boolean cookieSecure) {
        AuthenticationCookieManagerImpl authenticationCookieManager = new AuthenticationCookieManagerImpl();
        ReflectionTestUtils.setField(authenticationCookieManager, "cookieSecure", cookieSecure);
        ReflectionTestUtils.setField(authenticationCookieManager, "clock", Clock.fixed(NOW, ZoneOffset.UTC));
        return authenticationCookieManager;
    }
}
