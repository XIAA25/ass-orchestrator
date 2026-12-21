package com.ass.genericrepositories;

import com.ass.domain.user.User;
import java.util.Optional;

public interface UserCoreRepository {

    Optional<User> findById(long id);

    Optional<User> findByUsernameIgnoreCase(String username);

    Optional<String> findPasswordHashById(long id);

    /**
     * Persists a new user. Throws {@link com.ass.exceptions.UsernameAlreadyTakenException} when the
     * database's case-insensitive unique index rejects the username (concurrent registrations).
     */
    User create(User user, String passwordHash);
}
