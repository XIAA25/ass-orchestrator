package com.ass.entities;

import com.ass.domain.queue.QueueEntryStatus;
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

// Live queue state: one row per player currently in an activity's queue, deleted when they leave it.
// References are plain ids (foreign keys exist in SQL), as across feature and core boundaries.
@Entity
@Table(name = "queue_entry")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class QueueEntryEntity extends BaseEntity {

    @Column(name = "activity_id", nullable = false)
    private long activityId;

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private QueueEntryStatus status;

    @Column(name = "position", nullable = false)
    private int position;

    @Column(name = "skip_count", nullable = false)
    private int skipCount;

    @Column(name = "prioritized", nullable = false)
    private boolean prioritized;

    @Column(name = "offer_expires_at")
    private Instant offerExpiresAt;

    @Column(name = "play_started_at")
    private Instant playStartedAt;
}
