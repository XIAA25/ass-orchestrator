package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// At most one row per player and activity, kept so by the application under the queue lock.
@Entity
@Table(name = "queue_cooldown")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CourtesyCooldownEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "activity_id", nullable = false)
    private long activityId;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
