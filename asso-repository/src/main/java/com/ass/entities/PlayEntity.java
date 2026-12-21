package com.ass.entities;

import com.ass.domain.queue.PlayEndReason;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// History: one row per finished play. Never updated.
@Entity
@Table(name = "queue_play")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PlayEntity extends BaseEntity {

    // Null only for plays recorded before sessions existed.
    @Column(name = "session_id")
    private Long sessionId;

    @Column(name = "activity_id", nullable = false)
    private long activityId;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "started_at", nullable = false)
    private Instant startedAt;

    @Column(name = "ended_at", nullable = false)
    private Instant endedAt;

    @Column(name = "played_seconds", nullable = false)
    private long playedSeconds;

    @Column(name = "counted", nullable = false)
    private boolean counted;

    @Enumerated(EnumType.STRING)
    @Column(name = "end_reason", nullable = false, length = 30)
    private PlayEndReason endReason;
}
