package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// At most one row per session, player and activity, kept so by the application under the queue lock.
@Entity
@Table(name = "queue_fairness_credit")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class FairnessCreditEntity extends BaseEntity {

    @Column(name = "session_id", nullable = false)
    private long sessionId;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "activity_id", nullable = false)
    private long activityId;

    @Column(name = "forgiven_cycles", nullable = false)
    private int forgivenCycles;

    @Column(name = "catch_ups", nullable = false)
    private int catchUps;
}
