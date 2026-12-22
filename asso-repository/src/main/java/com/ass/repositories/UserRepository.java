package com.ass.repositories;

import com.ass.entities.UserEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {

    // lower(...) on both sides matches the ux_app_user_username_lower index, so the lookup can use it.
    @Query("select u from UserEntity u where lower(u.username) = lower(:username)")
    Optional<UserEntity> findByUsernameIgnoreCase(@Param("username") String username);

    @Query("select u.passwordHash from UserEntity u where u.id = :id")
    Optional<String> findPasswordHashById(@Param("id") Long id);

    @Query("select u.passwordResetCodeHash from UserEntity u"
            + " where u.id = :id and u.passwordResetCodeExpiresAt > :now")
    Optional<String> findPasswordResetCodeHash(@Param("id") Long id, @Param("now") Instant now);

    @Query("select u.discordUserId from UserEntity u where u.id = :id")
    Optional<String> findDiscordUserIdById(@Param("id") Long id);

    @Query("select u from UserEntity u order by lower(u.username)")
    List<UserEntity> findAllOrderByUsername();
}
