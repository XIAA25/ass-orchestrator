package com.ass.security;

import com.ass.domain.authentication.IssuedTokens;
import com.ass.domain.authentication.IssuedTokensBuilder;
import com.ass.genericrepositories.TokenManager;
import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** HS256 tokens signed with JWT_SECRET. Design: docs/decisions/ADR-006-authentication.md. */
@Component
public class JwtTokenManager implements TokenManager {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenManager.class);

    static final Duration ACCESS_TOKEN_LIFETIME = Duration.ofMinutes(15);
    static final Duration REFRESH_TOKEN_LIFETIME = Duration.ofDays(30);
    static final String TOKEN_TYPE_CLAIM = "token_type";

    // HS256 needs a key of at least 256 bits.
    private static final int MINIMUM_SECRET_BYTES = 32;

    @Value("${ass.security.jwt-secret:}")
    private String jwtSecret;

    @Autowired
    private Clock clock;

    private byte[] secretBytes;

    @PostConstruct
    void validateSecret() {
        secretBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
        if (secretBytes.length < MINIMUM_SECRET_BYTES) {
            throw new IllegalStateException(
                    "JWT_SECRET must be set and at least " + MINIMUM_SECRET_BYTES + " bytes long");
        }
    }

    @Override
    public IssuedTokens issue(long userId) {
        Instant now = clock.instant();
        Instant accessTokenExpiresAt = now.plus(ACCESS_TOKEN_LIFETIME);
        Instant refreshTokenExpiresAt = now.plus(REFRESH_TOKEN_LIFETIME);
        return IssuedTokensBuilder.builder()
                .accessToken(sign(userId, TokenType.ACCESS, now, accessTokenExpiresAt))
                .accessTokenExpiresAt(accessTokenExpiresAt)
                .refreshToken(sign(userId, TokenType.REFRESH, now, refreshTokenExpiresAt))
                .refreshTokenExpiresAt(refreshTokenExpiresAt)
                .build();
    }

    @Override
    public Optional<Long> resolveAccessToken(String token) {
        return resolve(token, TokenType.ACCESS);
    }

    @Override
    public Optional<Long> resolveRefreshToken(String token) {
        return resolve(token, TokenType.REFRESH);
    }

    private String sign(long userId, TokenType tokenType, Instant issuedAt, Instant expiresAt) {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .subject(Long.toString(userId))
                .claim(TOKEN_TYPE_CLAIM, tokenType.claimValue)
                .issueTime(Date.from(issuedAt))
                .expirationTime(Date.from(expiresAt))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.HS256), claims);
        try {
            jwt.sign(new MACSigner(secretBytes));
        } catch (JOSEException e) {
            // Only possible with an unusable key, which validateSecret() already rules out.
            throw new IllegalStateException("Could not sign an authentication token", e);
        }
        return jwt.serialize();
    }

    private Optional<Long> resolve(String token, TokenType expectedType) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        try {
            SignedJWT jwt = SignedJWT.parse(token);
            // Check the algorithm explicitly: never let the token choose how it is verified.
            if (!JWSAlgorithm.HS256.equals(jwt.getHeader().getAlgorithm())
                    || !jwt.verify(new MACVerifier(secretBytes))) {
                log.warn("Rejected an authentication token with an invalid signature or algorithm");
                return Optional.empty();
            }
            JWTClaimsSet claims = jwt.getJWTClaimsSet();
            Date expirationTime = claims.getExpirationTime();
            if (expirationTime == null || !expirationTime.toInstant().isAfter(clock.instant())) {
                return Optional.empty(); // Expiry is the normal end of a token's life: not worth a log line.
            }
            if (!expectedType.claimValue.equals(claims.getStringClaim(TOKEN_TYPE_CLAIM))) {
                log.warn("Rejected an authentication token of the wrong type (expected {})", expectedType.claimValue);
                return Optional.empty();
            }
            return Optional.of(Long.parseLong(claims.getSubject()));
        } catch (ParseException | JOSEException | NumberFormatException e) {
            log.warn("Rejected a malformed authentication token: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private enum TokenType {
        ACCESS("access"),
        REFRESH("refresh");

        private final String claimValue;

        TokenType(String claimValue) {
            this.claimValue = claimValue;
        }
    }
}
