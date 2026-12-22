package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// At most one row per rule and threshold, kept so by the application under the meta-game lock.
@Entity
@Table(name = "achievement_level")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AchievementLevelEntity extends BaseEntity {

    @Column(name = "rule_id", nullable = false)
    private long ruleId;

    @Column(name = "threshold", nullable = false)
    private int threshold;

    @Column(name = "reward", nullable = false)
    private int reward;
}
