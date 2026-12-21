package com.ass.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.ass.domain.authentication.IssuedTokens;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.util.ReflectionTestUtils;

class JwtTokenManagerTest {

    private static final String SECRET = "unit-test-secret-that-is-at-least-32-bytes";
    private static final Instant NOW = Instant.parse("2026-12-21T20:00:00Z");

    @Test
    void issuedTokensResolveToTheUserIdAndCarryTheirLifetimes() {
        JwtTokenManager jwtTokenManager = tokenManager(SECRET, NOW);

        IssuedTokens tokens = jwtTokenManager.issue(7L);

        assertThat(jwtTokenManager.resolveAccessToken(tokens.accessToken())).contains(7L);
        assertThat(jwtTokenManager.resolveRefreshToken(tokens.refreshToken())).contains(7L);
        assertThat(tokens.accessTokenExpiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        assertThat(tokens.refreshTokenExpiresAt()).isEqualTo(NOW.plus(Duration.ofDays(30)));
    }

    @Test
    void tokenTypesAreNotInterchangeable() {
        JwtTokenManager jwtTokenManager = tokenManager(SECRET, NOW);
        IssuedTokens tokens = jwtTokenManager.issue(7L);

        assertThat(jwtTokenManager.resolveRefreshToken(tokens.accessToken())).isEmpty();
        assertThat(jwtTokenManager.resolveAccessToken(tokens.refreshToken())).isEmpty();
    }

    @Test
    void accessTokenStopsWorkingWhenItExpires() {
        JwtTokenManager jwtTokenManager = tokenManager(SECRET, NOW);
        String accessToken = jwtTokenManager.issue(7L).accessToken();

        setClock(jwtTokenManager, NOW.plus(Duration.ofMinutes(15)).minusSeconds(1));
        assertThat(jwtTokenManager.resolveAccessToken(accessToken)).contains(7L);

        setClock(jwtTokenManager, NOW.plus(Duration.ofMinutes(15)));
        assertThat(jwtTokenManager.resolveAccessToken(accessToken)).isEmpty();
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String foreignToken = tokenManager("another-secret-that-is-also-32-bytes-long", NOW)
                .issue(7L)
                .accessToken();

        assertThat(tokenManager(SECRET, NOW).resolveAccessToken(foreignToken)).isEmpty();
    }

    @Test
    void tokenWithAlteredClaimsIsRejected() {
        JwtTokenManager jwtTokenManager = tokenManager(SECRET, NOW);
        String[] parts = jwtTokenManager.issue(7L).accessToken().split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        String alteredPayload = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        payload.replace("\"sub\":\"7\"", "\"sub\":\"1\"").getBytes(StandardCharsets.UTF_8));

        assertThat(jwtTokenManager.resolveAccessToken(parts[0] + "." + alteredPayload + "." + parts[2]))
                .isEmpty();
    }

    @Test
    void unsignedTokenIsRejected() {
        String header = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String payload = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString("{\"sub\":\"1\",\"token_type\":\"access\",\"exp\":4102444800}"
                        .getBytes(StandardCharsets.UTF_8));

        assertThat(tokenManager(SECRET, NOW).resolveAccessToken(header + "." + payload + "."))
                .isEmpty();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "not-a-token", "a.b.c"})
    void malformedTokensAreRejected(String token) {
        assertThat(tokenManager(SECRET, NOW).resolveAccessToken(token)).isEmpty();
    }

    @Test
    void secretShorterThan32BytesPreventsStartup() {
        assertThatThrownBy(() -> tokenManager("too-short", NOW))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    private static JwtTokenManager tokenManager(String secret, Instant now) {
        JwtTokenManager jwtTokenManager = new JwtTokenManager();
        ReflectionTestUtils.setField(jwtTokenManager, "jwtSecret", secret);
        setClock(jwtTokenManager, now);
        jwtTokenManager.validateSecret();
        return jwtTokenManager;
    }

    private static void setClock(JwtTokenManager jwtTokenManager, Instant now) {
        ReflectionTestUtils.setField(jwtTokenManager, "clock", Clock.fixed(now, ZoneOffset.UTC));
    }
}
