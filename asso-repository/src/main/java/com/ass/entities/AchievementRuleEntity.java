package com.ass.entities;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "achievement_rule")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AchievementRuleEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 80)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "statistic", nullable = false, length = 30)
    private AchievementStatistic statistic;

    @Enumerated(EnumType.STRING)
    @Column(name = "scope", length = 20)
    private AchievementScope scope;

    @Column(name = "activity_id")
    private Long activityId;

    @Column(name = "resets_after_prestige", nullable = false)
    private boolean resetsAfterPrestige;

    @Column(name = "secret", nullable = false)
    private boolean secret;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;
}
