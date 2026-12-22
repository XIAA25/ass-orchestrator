package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Exactly one row, created by migration V17.
@Entity
@Table(name = "achievement_settings")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AchievementSettingsEntity extends BaseEntity {

    @Column(name = "prestige_threshold", nullable = false)
    private int prestigeThreshold;

    @Column(name = "prestige_reward", nullable = false)
    private int prestigeReward;
}
