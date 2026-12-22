package com.ass.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// One restaurant of one poll.
@Entity
@Table(name = "dinner_option")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DinnerOptionEntity extends BaseEntity {

    @Column(name = "poll_id", nullable = false)
    private long pollId;

    @Column(name = "restaurant_id", nullable = false)
    private long restaurantId;

    @Column(name = "shortlisted", nullable = false)
    private boolean shortlisted;
}
