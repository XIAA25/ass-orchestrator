package com.ass.services;

import com.ass.domain.authentication.AuthenticationResult;
import com.ass.domain.authentication.AuthenticationResultBuilder;
import com.ass.domain.authentication.PasswordResetCode;
import com.ass.domain.authentication.PasswordResetCodeBuilder;
import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.domain.user.UserRegistration;
import com.ass.exceptions.AdminPasswordNotChangeableException;
import com.ass.exceptions.InvalidCredentialsException;
import com.ass.exceptions.InvalidPasswordResetCodeException;
import com.ass.exceptions.InvalidTokenException;
import com.ass.exceptions.UserBannedException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.exceptions.WrongCurrentPasswordException;
import com.ass.genericrepositories.TokenManager;
import com.ass.genericrepositories.UserCoreRepository;
import jakarta.annotation.PostConstruct;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthenticationService {

    // No 0/O, 1/I/L or U: a code is read from one screen and typed on another. 30^8 codes, valid for an hour, checked
    // with a deliberately slow hash: guessing one is hopeless.
    private static final String RESET_CODE_CHARACTERS = "ABCDEFGHJKMNPQRSTVWXYZ23456789";
    private static final int RESET_CODE_LENGTH = 8;
    static final Duration RESET_CODE_LIFETIME = Duration.ofHours(1);

    private final SecureRandom secureRandom = new SecureRandom();

    @Autowired
    private UserService userService;

    @Autowired
    private UserCoreRepository userCoreRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenManager tokenManager;

    @Autowired
    private Clock clock;

    // Compared against when the username does not exist, so an unknown username costs the same
    // hashing time as a wrong password and response times do not reveal which usernames exist.
    private String timingEqualizationHash;

    @PostConstruct
    void initTimingEqualizationHash() {
        timingEqualizationHash = passwordEncoder.encode("timing-equalization-only");
    }

    /** Registering logs the new player in, as in v2. */
    public AuthenticationResult register(UserRegistration registration) {
        return authenticated(userService.registerPlayer(registration));
    }

    public AuthenticationResult login(String username, String password) {
        Optional<User> user = userService.findByUsername(username);
        String passwordHash = user.flatMap(found -> userCoreRepository.findPasswordHashById(found.id()))
                .orElse(timingEqualizationHash);
        boolean passwordUsable = UserService.isPasswordWithinHashLimit(password);
        boolean passwordMatches = passwordEncoder.matches(passwordUsable ? password : "", passwordHash);
        if (user.isEmpty() || !passwordUsable || !passwordMatches) {
            throw new InvalidCredentialsException();
        }
        return authenticated(user.orElseThrow(InvalidCredentialsException::new));
    }

    public AuthenticationResult refresh(String refreshToken) {
        long userId = tokenManager.resolveRefreshToken(refreshToken).orElseThrow(InvalidTokenException::new);
        // A banned player is simply logged out here; logging in again tells them why.
        User user =
                userService.findById(userId).filter(found -> !found.isBanned()).orElseThrow(InvalidTokenException::new);
        return authenticated(user);
    }

    /** A player replaces their own password; an admin cannot. Their other devices stay logged in (accounts spec, Au-D5). */
    @Transactional
    public void changePassword(long userId, String currentPassword, String newPassword) {
        requirePasswordChangeable(userId);
        String passwordHash =
                userCoreRepository.findPasswordHashById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!UserService.isPasswordWithinHashLimit(currentPassword)
                || !passwordEncoder.matches(currentPassword, passwordHash)) {
            throw new WrongCurrentPasswordException();
        }
        UserService.requireValidPassword(newPassword);
        userCoreRepository.updatePasswordHash(userId, passwordEncoder.encode(newPassword));
    }

    /**
     * Admin: a code for a player who forgot their password. The admin recognised them in person and passes it on. It
     * works once, for an hour, and replaces an earlier code.
     */
    @Transactional
    public PasswordResetCode createPasswordResetCode(long userId) {
        requirePasswordChangeable(userId);
        StringBuilder characters = new StringBuilder();
        for (int i = 0; i < RESET_CODE_LENGTH; i++) {
            characters.append(RESET_CODE_CHARACTERS.charAt(secureRandom.nextInt(RESET_CODE_CHARACTERS.length())));
        }
        Instant expiresAt = clock.instant().plus(RESET_CODE_LIFETIME);
        userCoreRepository.updatePasswordResetCode(userId, passwordEncoder.encode(characters), expiresAt);
        // Shown as two groups of four, easier to read out and to type.
        return PasswordResetCodeBuilder.builder()
                .code(characters.insert(RESET_CODE_LENGTH / 2, '-').toString())
                .expiresAt(expiresAt)
                .build();
    }

    /** Sets a new password with the admin's code, and logs the user in. */
    @Transactional
    public AuthenticationResult resetPassword(String username, String code, String newPassword) {
        UserService.requireValidPassword(newPassword);
        Optional<User> user = userService.findByUsername(username);
        // As in login: the same work, and the same answer, whether or not the username or a code exists.
        String codeHash = user.flatMap(
                        found -> userCoreRepository.findPasswordResetCodeHashForUpdate(found.id(), clock.instant()))
                .orElse(timingEqualizationHash);
        String typed = code.toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", "");
        boolean codeMatches = typed.length() == RESET_CODE_LENGTH && passwordEncoder.matches(typed, codeHash);
        if (user.isEmpty() || !codeMatches) {
            throw new InvalidPasswordResetCodeException();
        }
        User found = user.orElseThrow(InvalidPasswordResetCodeException::new);
        userCoreRepository.updatePasswordHash(found.id(), passwordEncoder.encode(newPassword));
        return authenticated(found);
    }

    private void requirePasswordChangeable(long userId) {
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (user.role() == Role.ADMIN) {
            throw new AdminPasswordNotChangeableException();
        }
    }

    // Every way in passes here, after the password or code was checked: only its owner learns that an account is
    // banned.
    private AuthenticationResult authenticated(User user) {
        if (user.isBanned()) {
            throw new UserBannedException();
        }
        return AuthenticationResultBuilder.builder()
                .user(user)
                .tokens(tokenManager.issue(user.id()))
                .build();
    }
}
