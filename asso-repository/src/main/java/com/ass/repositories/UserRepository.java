package com.ass.repositories;

import com.ass.entities.UserEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    // lower(...) on both sides matches the ux_app_user_username_lower index, so the lookup can use it.
    @Query("select u from UserEntity u where lower(u.username) = lower(:username)")
    Optional<UserEntity> findByUsernameIgnoreCase(@Param("username") String username);

    @Query("select u.passwordHash from UserEntity u where u.id = :id")
    Optional<String> findPasswordHashById(@Param("id") Long id);

    // Native, because it locks the row but reads one column: a second request waits here, and PostgreSQL then checks
    // the condition again on the row as the first request left it (without a code). An entity would come from
    // Hibernate's cache, as it was before.
    @Query(
            value = "SELECT password_reset_code_hash FROM app_user"
                    + " WHERE id = :id AND password_reset_code_expires_at > :now FOR UPDATE",
            nativeQuery = true)
    Optional<String> findPasswordResetCodeHashForUpdate(@Param("id") Long id, @Param("now") Instant now);

    @Query("select u.discordUserId from UserEntity u where u.id = :id")
    Optional<String> findDiscordUserIdById(@Param("id") Long id);

    @Query("select distinct u.discordUserId from UserEntity u"
            + " where u.id in :ids and u.discordUserId is not null and u.bannedAt is null")
    List<String> findDiscordUserIdsByIds(@Param("ids") Collection<Long> ids);

    @Query("select distinct u.discordUserId from UserEntity u"
            + " where u.lastSeenAt >= :since and u.discordUserId is not null and u.bannedAt is null")
    List<String> findDiscordUserIdsSeenSince(@Param("since") Instant since);

    // One statement without loading the user: it runs next to every other request of theirs.
    @Modifying
    @Query("update UserEntity u set u.lastSeenAt = :lastSeenAt where u.id = :id")
    void updateLastSeenAt(@Param("id") Long id, @Param("lastSeenAt") Instant lastSeenAt);

    @Query("select u from UserEntity u order by lower(u.username)")
    List<UserEntity> findAllOrderByUsername();
}
