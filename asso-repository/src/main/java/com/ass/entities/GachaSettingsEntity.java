package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Exactly one row, created by migration V23.
@Entity
@Table(name = "gacha_settings")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GachaSettingsEntity extends BaseEntity {

    @Column(name = "pull_price", nullable = false)
    private int pullPrice;

    @Column(name = "max_waiting_creations", nullable = false)
    private int maxWaitingCreations;

    @Column(name = "prestige_bonus_percent", nullable = false)
    private int prestigeBonusPercent;

    @Column(name = "max_bonus_prestiges", nullable = false)
    private int maxBonusPrestiges;

    @Column(name = "nsfw_pictures_allowed", nullable = false)
    private boolean nsfwPicturesAllowed;
}
