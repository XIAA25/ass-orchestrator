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

// Only added, never updated.
@Entity
@Table(name = "achievement_prestige")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PrestigeEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "reward", nullable = false)
    private int reward;

    @Column(name = "prestiged_at", nullable = false)
    private Instant prestigedAt;
}
