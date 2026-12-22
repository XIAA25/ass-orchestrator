package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// The place of one activity in one player's order. At most one row per player and activity, kept so by the
// application under the queue lock.
@Entity
@Table(name = "queue_activity_order")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ActivityOrderEntity extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private long userId;

    @Column(name = "activity_id", nullable = false)
    private long activityId;

    @Column(name = "position", nullable = false)
    private int position;
}
