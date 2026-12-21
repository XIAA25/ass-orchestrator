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

// The global queue state. Exactly one row, created by migration V4.
@Entity
@Table(name = "queue_state")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QueueStateEntity extends BaseEntity {

    // Null while the queues run.
    @Column(name = "paused_since")
    private Instant pausedSince;
}
