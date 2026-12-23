package com.ass.entities;

import com.ass.domain.dinner.DinnerPhase;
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

// The newest row is the current poll.
@Entity
@Table(name = "dinner_poll")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DinnerPollEntity extends BaseEntity {

    @Enumerated(EnumType.STRING)
    @Column(name = "phase", nullable = false, length = 20)
    private DinnerPhase phase;

    @Column(name = "voting_ends_at", nullable = false)
    private Instant votingEndsAt;

    @Column(name = "ordering_ends_at", nullable = false)
    private Instant orderingEndsAt;

    @Column(name = "hidden", nullable = false)
    private boolean hidden;

    @Column(name = "first_voter_id")
    private Long firstVoterId;

    @Column(name = "first_voted_at")
    private Instant firstVotedAt;
}
