package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import com.ass.domain.user.UserRegistration;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.exceptions.InvalidPasswordException;
import com.ass.exceptions.InvalidUsernameException;
import com.ass.exceptions.UsernameAlreadyTakenException;
import com.ass.genericrepositories.UserCoreRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final String VALID_PASSWORD = "correct-horse";

    @Mock
    private UserCoreRepository userCoreRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void registerPlayerTrimsUsernameHashesPasswordAndAssignsPlayerRole() {
        when(userCoreRepository.findByUsernameIgnoreCase("player1")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn("hashed");
        when(userCoreRepository.create(any(User.class), eq("hashed")))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.registerPlayer(registration("  player1 ", VALID_PASSWORD));

        assertThat(user)
                .usingRecursiveComparison()
                .isEqualTo(UserBuilder.builder()
                        .username("player1")
                        .role(Role.PLAYER)
                        .gachaOptIn(true)
                        .achievementsOptIn(false)
                        .build());
    }

    @Test
    void createAdminAssignsAdminRole() {
        when(userCoreRepository.findByUsernameIgnoreCase("root")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(VALID_PASSWORD)).thenReturn("hashed");
        when(userCoreRepository.create(any(User.class), eq("hashed")))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.createAdmin(registration("root", VALID_PASSWORD));

        assertThat(user.role()).isEqualTo(Role.ADMIN);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"ab", "a-username-that-is-far-too-long-xx", "has space", "émile", "semi;colon"})
    void registerRejectsInvalidUsername(String username) {
        assertThatThrownBy(() -> userService.registerPlayer(registration(username, VALID_PASSWORD)))
                .isInstanceOf(InvalidUsernameException.class);
        verify(userCoreRepository, never()).create(any(User.class), anyString());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"1234567"})
    void registerRejectsTooShortPassword(String password) {
        assertThatThrownBy(() -> userService.registerPlayer(registration("player1", password)))
                .isInstanceOf(InvalidPasswordException.class);
    }

    @Test
    void registerRejectsPasswordLongerThan72BytesEvenWhenShortInCharacters() {
        String password = "€".repeat(25); // 25 characters, 75 bytes in UTF-8

        assertThatThrownBy(() -> userService.registerPlayer(registration("player1", password)))
                .isInstanceOf(InvalidPasswordException.class);
    }

    @Test
    void registerAcceptsPasswordOfExactly72Bytes() {
        String password = "a".repeat(72);
        when(userCoreRepository.findByUsernameIgnoreCase("player1")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(password)).thenReturn("hashed");
        when(userCoreRepository.create(any(User.class), eq("hashed")))
                .thenAnswer(invocation -> invocation.getArgument(0));

        User user = userService.registerPlayer(registration("player1", password));

        assertThat(user.username()).isEqualTo("player1");
    }

    @Test
    void registerRejectsUsernameThatAlreadyExists() {
        User existing = UserBuilder.builder()
                .id(1L)
                .username("player1")
                .role(Role.PLAYER)
                .build();
        when(userCoreRepository.findByUsernameIgnoreCase("Player1")).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> userService.registerPlayer(registration("Player1", VALID_PASSWORD)))
                .isInstanceOf(UsernameAlreadyTakenException.class);
        verify(userCoreRepository, never()).create(any(User.class), anyString());
    }

    @Test
    void findByUsernameTrimsAndHandlesNull() {
        when(userCoreRepository.findByUsernameIgnoreCase("player1")).thenReturn(Optional.empty());
        when(userCoreRepository.findByUsernameIgnoreCase("")).thenReturn(Optional.empty());

        assertThat(userService.findByUsername(" player1 ")).isEmpty();
        assertThat(userService.findByUsername(null)).isEmpty();
    }

    private static UserRegistration registration(String username, String password) {
        return UserRegistrationBuilder.builder()
                .username(username)
                .password(password)
                .gachaOptIn(true)
                .achievementsOptIn(false)
                .build();
    }
}
