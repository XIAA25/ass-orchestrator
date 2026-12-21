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

// Owned by the queue feature, hence the queue_ prefix; "arcade session" avoids the clash with HTTP and
// Hibernate sessions (glossary).
@Entity
@Table(name = "queue_arcade_session")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ArcadeSessionEntity extends BaseEntity {

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    // Null while the session runs.
    @Column(name = "ended_at")
    private Instant endedAt;
}
