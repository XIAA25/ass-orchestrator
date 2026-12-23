package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Exactly one row, created by migration V9.
@Entity
@Table(name = "queue_settings")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QueueSettingsEntity extends BaseEntity {

    @Column(name = "turn_offer_seconds", nullable = false)
    private int turnOfferSeconds;

    @Column(name = "cross_activity_turn_offer_seconds", nullable = false)
    private int crossActivityTurnOfferSeconds;

    @Column(name = "courtesy_cooldown_seconds", nullable = false)
    private int courtesyCooldownSeconds;

    @Column(name = "max_catch_up_cycles", nullable = false)
    private int maxCatchUpCycles;

    @Column(name = "coins_per_cycle", nullable = false)
    private int coinsPerCycle;
}
