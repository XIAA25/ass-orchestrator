package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.dinner.DinnerPhase;
import com.ass.domain.dinner.DinnerPoll;
import com.ass.domain.dinner.DinnerPollBuilder;
import com.ass.entities.DinnerPollEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DinnerPollEntityMapperTest {

    @InjectMocks
    private DinnerPollEntityMapper dinnerPollEntityMapper;

    @Test
    void everyFieldSurvivesTheRoundTrip() {
        DinnerPoll dinnerPoll = DinnerPollBuilder.builder()
                .id(3L)
                .phase(DinnerPhase.ORDERING)
                .votingEndsAt(Instant.parse("2026-12-23T18:00:00Z"))
                .orderingEndsAt(Instant.parse("2026-12-23T18:30:00Z"))
                .hidden(true)
                .firstVoterId(5L)
                .firstVotedAt(Instant.parse("2026-12-23T17:45:00Z"))
                .build();
        DinnerPollEntity dinnerPollEntity = new DinnerPollEntity();
        dinnerPollEntity.setId(3L);

        dinnerPollEntityMapper.copyToEntity(dinnerPoll, dinnerPollEntity);

        assertThat(dinnerPollEntityMapper.toDomain(dinnerPollEntity))
                .usingRecursiveComparison()
                .isEqualTo(dinnerPoll);
    }
}
