package com.ass.genericrepositories;

import com.ass.domain.user.User;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface UserCoreRepository {

    Optional<User> findById(long id);

    List<User> findAllByIds(Collection<Long> ids);

    /** Every user, sorted by username ignoring case. */
    List<User> findAll();

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<String> findPasswordHashById(long id);

    /** The user's own Discord user id. Not part of {@link User}, so it never travels in a list of users. */
    Optional<String> findDiscordUserIdById(long id);

    /** Must run in a transaction. Throws {@link com.ass.exceptions.UserNotFoundException} for an unknown user. */
    void updateDiscordUserId(long id, String discordUserId);

    /**
     * Persists a new user. Throws {@link com.ass.exceptions.UsernameAlreadyTakenException} when the
     * database's case-insensitive unique index rejects the username (concurrent registrations).
     */
    User create(User user, String passwordHash);
}
