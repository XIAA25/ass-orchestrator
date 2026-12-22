package com.ass.services;

import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import com.ass.domain.user.UserRegistration;
import com.ass.exceptions.InvalidDiscordUserIdException;
import com.ass.exceptions.InvalidPasswordException;
import com.ass.exceptions.InvalidUsernameException;
import com.ass.exceptions.UsernameAlreadyTakenException;
import com.ass.genericrepositories.UserCoreRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("[A-Za-z0-9_.-]{3,32}");
    private static final Pattern DISCORD_USER_ID_PATTERN = Pattern.compile("[0-9]{15,25}");
    private static final int PASSWORD_MIN_LENGTH = 8;

    // BCrypt only reads the first 72 bytes of its input; Spring Security rejects longer input instead of truncating.
    static final int PASSWORD_MAX_BYTES = 72;

    // The page asks something every few seconds: once a minute is precise enough, and saves nearly every write.
    private static final Duration LAST_SEEN_PRECISION = Duration.ofMinutes(1);

    @Autowired
    private UserCoreRepository userCoreRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Clock clock;

    public User registerPlayer(UserRegistration registration) {
        return create(registration, Role.PLAYER);
    }

    public User createAdmin(UserRegistration registration) {
        return create(registration, Role.ADMIN);
    }

    public Optional<User> findById(long id) {
        return userCoreRepository.findById(id);
    }

    /** Every user, sorted by username, e.g. for the admin to pick a player. */
    public List<User> listUsers() {
        return userCoreRepository.findAll();
    }

    /** One query for many users, e.g. the usernames shown in a queue. */
    public List<User> findAllByIds(Collection<Long> ids) {
        return userCoreRepository.findAllByIds(ids);
    }

    public Optional<User> findByUsername(String username) {
        return userCoreRepository.findByUsernameIgnoreCase(normalizeUsername(username));
    }

    public Optional<String> findDiscordUserId(long id) {
        return userCoreRepository.findDiscordUserIdById(id);
    }

    /** Notes that the user has the page open. Called for every request; writes at most once a minute. */
    @Transactional
    public void recordSeen(User user) {
        Instant now = clock.instant();
        if (user.lastSeenAt() == null
                || !user.lastSeenAt().plus(LAST_SEEN_PRECISION).isAfter(now)) {
            userCoreRepository.updateLastSeenAt(user.id(), now);
        }
    }

    public List<String> findDiscordUserIds(Collection<Long> ids) {
        return userCoreRepository.findDiscordUserIdsByIds(ids);
    }

    public List<String> findDiscordUserIdsSeenSince(Instant since) {
        return userCoreRepository.findDiscordUserIdsSeenSince(since);
    }

    /** Sets where the user gets Discord messages; null turns them off. */
    @Transactional
    public void updateDiscordUserId(long id, String discordUserId) {
        if (discordUserId != null
                && !DISCORD_USER_ID_PATTERN.matcher(discordUserId).matches()) {
            throw new InvalidDiscordUserIdException();
        }
        userCoreRepository.updateDiscordUserId(id, discordUserId);
    }

    /** Switches the meta-game (gacha and achievements together) on or off for the user. Nothing is deleted. */
    @Transactional
    public void updateMetaGameOptIn(long id, boolean metaGameOptIn) {
        userCoreRepository.updateMetaGameOptIn(id, metaGameOptIn);
    }

    static boolean isPasswordWithinHashLimit(String password) {
        return password != null && password.getBytes(StandardCharsets.UTF_8).length <= PASSWORD_MAX_BYTES;
    }

    static void requireValidPassword(String password) {
        if (password == null || password.length() < PASSWORD_MIN_LENGTH || !isPasswordWithinHashLimit(password)) {
            throw new InvalidPasswordException();
        }
    }

    private User create(UserRegistration registration, Role role) {
        String username = normalizeUsername(registration.username());
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new InvalidUsernameException();
        }
        String password = registration.password();
        requireValidPassword(password);
        // Gives a clear error in the common case; the unique index in the database covers the
        // concurrent case, and the repository translates its violation into the same exception.
        if (userCoreRepository.findByUsernameIgnoreCase(username).isPresent()) {
            throw new UsernameAlreadyTakenException(username);
        }
        User user = UserBuilder.builder()
                .username(username)
                .role(role)
                .metaGameOptIn(registration.metaGameOptIn())
                .build();
        return userCoreRepository.create(user, passwordEncoder.encode(password));
    }

    private static String normalizeUsername(String username) {
        return username == null ? "" : username.trim();
    }
}
