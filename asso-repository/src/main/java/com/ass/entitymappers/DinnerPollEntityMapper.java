package com.ass.entitymappers;

import com.ass.domain.dinner.DinnerPoll;
import com.ass.domain.dinner.DinnerPollBuilder;
import com.ass.entities.DinnerPollEntity;
import org.springframework.stereotype.Component;

@Component
public class DinnerPollEntityMapper {

    public DinnerPoll toDomain(DinnerPollEntity dinnerPollEntity) {
        return DinnerPollBuilder.builder()
                .id(dinnerPollEntity.getId())
                .phase(dinnerPollEntity.getPhase())
                .votingEndsAt(dinnerPollEntity.getVotingEndsAt())
                .orderingEndsAt(dinnerPollEntity.getOrderingEndsAt())
                .hidden(dinnerPollEntity.isHidden())
                .firstVoterId(dinnerPollEntity.getFirstVoterId())
                .firstVotedAt(dinnerPollEntity.getFirstVotedAt())
                .build();
    }

    /** Copies every field onto a new or loaded row, keeping its id and timestamps. */
    public void copyToEntity(DinnerPoll dinnerPoll, DinnerPollEntity dinnerPollEntity) {
        dinnerPollEntity.setPhase(dinnerPoll.phase());
        dinnerPollEntity.setVotingEndsAt(dinnerPoll.votingEndsAt());
        dinnerPollEntity.setOrderingEndsAt(dinnerPoll.orderingEndsAt());
        dinnerPollEntity.setHidden(dinnerPoll.hidden());
        dinnerPollEntity.setFirstVoterId(dinnerPoll.firstVoterId());
        dinnerPollEntity.setFirstVotedAt(dinnerPoll.firstVotedAt());
    }
}
