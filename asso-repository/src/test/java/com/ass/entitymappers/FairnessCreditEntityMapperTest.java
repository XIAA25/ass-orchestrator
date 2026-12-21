package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.FairnessCredit;
import com.ass.domain.queue.FairnessCreditBuilder;
import com.ass.entities.FairnessCreditEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FairnessCreditEntityMapperTest {

    private static final FairnessCredit CREDIT = FairnessCreditBuilder.builder()
            .userId(100L)
            .forgivenCycles(6)
            .catchUps(3)
            .build();

    @InjectMocks
    private FairnessCreditEntityMapper fairnessCreditEntityMapper;

    @Test
    void toDomainCopiesTheCounters() {
        FairnessCreditEntity fairnessCreditEntity = FairnessCreditEntity.builder()
                .sessionId(1L)
                .activityId(2L)
                .userId(100L)
                .forgivenCycles(6)
                .catchUps(3)
                .build();

        assertThat(fairnessCreditEntityMapper.toDomain(fairnessCreditEntity))
                .usingRecursiveComparison()
                .isEqualTo(CREDIT);
    }

    @Test
    void copyToEntityKeepsTheSessionActivityIdAndCreationTime() {
        Instant created = Instant.parse("2026-12-21T19:00:00Z");
        FairnessCreditEntity loaded = FairnessCreditEntity.builder()
                .sessionId(1L)
                .activityId(2L)
                .userId(100L)
                .build();
        loaded.setId(7L);
        loaded.setCreated(created);

        fairnessCreditEntityMapper.copyToEntity(CREDIT, loaded);

        assertThat(loaded.getId()).isEqualTo(7L);
        assertThat(loaded.getCreated()).isEqualTo(created);
        assertThat(loaded.getSessionId()).isEqualTo(1L);
        assertThat(loaded.getActivityId()).isEqualTo(2L);
        assertThat(fairnessCreditEntityMapper.toDomain(loaded))
                .usingRecursiveComparison()
                .isEqualTo(CREDIT);
    }
}
