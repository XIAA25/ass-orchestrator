package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ass.domain.authentication.AuthenticationResult;
import com.ass.domain.authentication.AuthenticationResultBuilder;
import com.ass.domain.authentication.IssuedTokens;
import com.ass.domain.authentication.IssuedTokensBuilder;
import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import com.ass.domain.user.UserRegistration;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.exceptions.InvalidCredentialsException;
import com.ass.exceptions.InvalidTokenException;
import com.ass.genericrepositories.TokenManager;
import com.ass.genericrepositories.UserCoreRepository;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    private static final User PLAYER = UserBuilder.builder()
            .id(7L)
            .username("player1")
            .role(Role.PLAYER)
            .gachaOptIn(true)
            .achievementsOptIn(true)
            .build();

    private static final IssuedTokens TOKENS = IssuedTokensBuilder.builder()
            .accessToken("access")
            .accessTokenExpiresAt(Instant.parse("2026-12-21T20:15:00Z"))
            .refreshToken("refresh")
            .refreshTokenExpiresAt(Instant.parse("2027-01-20T20:00:00Z"))
            .build();

    private static final AuthenticationResult AUTHENTICATED_PLAYER =
            AuthenticationResultBuilder.builder().user(PLAYER).tokens(TOKENS).build();

    @Mock
    private UserService userService;

    @Mock
    private UserCoreRepository userCoreRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenManager tokenManager;

    @InjectMocks
    private AuthenticationService authenticationService;

    @BeforeEach
    void initTimingEqualizationHash() {
        when(passwordEncoder.encode(anyString())).thenReturn("timing-hash");
        authenticationService.initTimingEqualizationHash();
    }

    @Test
    void registerLogsTheNewPlayerIn() {
        UserRegistration registration = UserRegistrationBuilder.builder()
                .username("player1")
                .password("correct-horse")
                .build();
        when(userService.registerPlayer(registration)).thenReturn(PLAYER);
        when(tokenManager.issue(7L)).thenReturn(TOKENS);

        assertThat(authenticationService.register(registration))
                .usingRecursiveComparison()
                .isEqualTo(AUTHENTICATED_PLAYER);
    }

    @Test
    void loginWithCorrectPasswordIssuesTokens() {
        when(userService.findByUsername("player1")).thenReturn(Optional.of(PLAYER));
        when(userCoreRepository.findPasswordHashById(7L)).thenReturn(Optional.of("stored-hash"));
        when(passwordEncoder.matches("correct-horse", "stored-hash")).thenReturn(true);
        when(tokenManager.issue(7L)).thenReturn(TOKENS);

        assertThat(authenticationService.login("player1", "correct-horse"))
                .usingRecursiveComparison()
                .isEqualTo(AUTHENTICATED_PLAYER);
    }

    @Test
    void loginWithWrongPasswordFails() {
        when(userService.findByUsername("player1")).thenReturn(Optional.of(PLAYER));
        when(userCoreRepository.findPasswordHashById(7L)).thenReturn(Optional.of("stored-hash"));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        assertThatThrownBy(() -> authenticationService.login("player1", "wrong-password"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(tokenManager, never()).issue(anyLong());
    }

    @Test
    void loginWithUnknownUsernameStillSpendsHashingTimeThenFails() {
        when(userService.findByUsername("nobody")).thenReturn(Optional.empty());
        when(passwordEncoder.matches("timing-equalization-only", "timing-hash")).thenReturn(true);

        // Even a password that matches the timing hash must not log anybody in.
        assertThatThrownBy(() -> authenticationService.login("nobody", "timing-equalization-only"))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(passwordEncoder).matches("timing-equalization-only", "timing-hash");
        verify(tokenManager, never()).issue(anyLong());
    }

    @Test
    void loginWithOverlongPasswordFailsWithoutPassingItToTheEncoder() {
        when(userService.findByUsername("player1")).thenReturn(Optional.of(PLAYER));
        when(userCoreRepository.findPasswordHashById(7L)).thenReturn(Optional.of("stored-hash"));

        assertThatThrownBy(() -> authenticationService.login("player1", "x".repeat(73)))
                .isInstanceOf(InvalidCredentialsException.class);
        verify(passwordEncoder).matches("", "stored-hash");
    }

    @Test
    void loginWithNullPasswordFails() {
        when(userService.findByUsername("player1")).thenReturn(Optional.of(PLAYER));
        when(userCoreRepository.findPasswordHashById(7L)).thenReturn(Optional.of("stored-hash"));

        assertThatThrownBy(() -> authenticationService.login("player1", null))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void refreshWithValidTokenIssuesNewTokens() {
        when(tokenManager.resolveRefreshToken("refresh")).thenReturn(Optional.of(7L));
        when(userService.findById(7L)).thenReturn(Optional.of(PLAYER));
        when(tokenManager.issue(7L)).thenReturn(TOKENS);

        assertThat(authenticationService.refresh("refresh"))
                .usingRecursiveComparison()
                .isEqualTo(AUTHENTICATED_PLAYER);
    }

    @Test
    void refreshWithInvalidTokenFails() {
        when(tokenManager.resolveRefreshToken("forged")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticationService.refresh("forged")).isInstanceOf(InvalidTokenException.class);
    }

    @Test
    void refreshForDeletedUserFails() {
        when(tokenManager.resolveRefreshToken("refresh")).thenReturn(Optional.of(7L));
        when(userService.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authenticationService.refresh("refresh")).isInstanceOf(InvalidTokenException.class);
        verify(tokenManager, never()).issue(anyLong());
    }
}
