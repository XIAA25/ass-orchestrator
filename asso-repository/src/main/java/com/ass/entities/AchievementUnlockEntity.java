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

// Only seenAt ever changes. At most one row per user, level, activity and run, kept so by the application under the
// meta-game
// lock.
@Entity
@Table(name = "achievement_unlock")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AchievementUnlockEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "level_id", nullable = false)
    private Long levelId;

    @Column(name = "activity_id")
    private Long activityId;

    @Column(name = "run")
    private Integer run;

    @Column(name = "reward", nullable = false)
    private int reward;

    @Column(name = "unlocked_at", nullable = false)
    private Instant unlockedAt;

    // Null until the player closes the notice about it. Written by AchievementUnlockRepository.markSeen only.
    @Column(name = "seen_at")
    private Instant seenAt;
}
