package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Owned by the queue feature, hence the queue_ prefix (architecture: data ownership).
@Entity
@Table(name = "queue_activity")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ActivityEntity extends BaseEntity {

    @Column(name = "name", nullable = false, length = 50)
    private String name;

    @Column(name = "capacity", nullable = false)
    private int capacity;

    @Column(name = "minimum_cycle_seconds", nullable = false)
    private int minimumCycleSeconds;

    @Column(name = "coins_per_cycle")
    private Integer coinsPerCycle;

    @Column(name = "enabled", nullable = false)
    private boolean enabled;
}
