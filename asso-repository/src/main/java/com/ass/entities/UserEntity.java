package com.ass.entities;

import com.ass.domain.user.Role;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.DynamicUpdate;

// "user" is a reserved word in PostgreSQL, hence app_user.
// @DynamicUpdate writes only the changed columns. By default every column is written, so saving a Discord id read just
// before a ban would put the old "not banned" back.
@Entity
@DynamicUpdate
@Table(name = "app_user")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class UserEntity extends BaseEntity {

    @Column(name = "username", nullable = false, length = 32)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    private Role role;

    @Column(name = "meta_game_opt_in", nullable = false)
    private boolean metaGameOptIn;

    @Column(name = "discord_user_id", length = 25)
    private String discordUserId;

    @Column(name = "password_reset_code_hash", length = 100)
    private String passwordResetCodeHash;

    @Column(name = "password_reset_code_expires_at")
    private Instant passwordResetCodeExpiresAt;

    @Column(name = "banned_at")
    private Instant bannedAt;

    @Column(name = "last_seen_at")
    private Instant lastSeenAt;
}
