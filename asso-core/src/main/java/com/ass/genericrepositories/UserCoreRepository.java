package com.ass.genericrepositories;

import com.ass.domain.user.User;
import java.time.Instant;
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

    /** Must run in a transaction. Also clears the user's reset code: it was for the password being replaced. */
    void updatePasswordHash(long id, String passwordHash);

    /**
     * The hash of the user's reset code, if they have one that is still valid at {@code now}. Must run in the
     * transaction that uses the code: the user stays locked until it ends, so a code sent twice at once works once.
     */
    Optional<String> findPasswordResetCodeHashForUpdate(long id, Instant now);

    /** Must run in a transaction. Replaces the user's previous code, if any. */
    void updatePasswordResetCode(long id, String codeHash, Instant expiresAt);

    /** The user's own Discord user id. Not part of {@link User}, so it never travels in a list of users. */
    Optional<String> findDiscordUserIdById(long id);

    /** Must run in a transaction. Throws {@link com.ass.exceptions.UserNotFoundException} for an unknown user. */
    void updateDiscordUserId(long id, String discordUserId);

    /** Must run in a transaction. Throws {@link com.ass.exceptions.UserNotFoundException} for an unknown user. */
    void updateMetaGameOptIn(long id, boolean metaGameOptIn);

    /** Those of these users who get Discord messages and are not banned. */
    List<String> findDiscordUserIdsByIds(Collection<Long> ids);

    /** Everyone who had the page open since then, gets Discord messages and is not banned. */
    List<String> findDiscordUserIdsSeenSince(Instant since);

    /** Must run in a transaction. */
    void updateLastSeenAt(long id, Instant lastSeenAt);

    /** Must run in a transaction. Null lifts the ban. Throws {@link com.ass.exceptions.UserNotFoundException}. */
    void updateBannedAt(long id, Instant bannedAt);

    /**
     * Persists a new user. Throws {@link com.ass.exceptions.UsernameAlreadyTakenException} when the
     * database's case-insensitive unique index rejects the username (concurrent registrations).
     */
    User create(User user, String passwordHash);
}
