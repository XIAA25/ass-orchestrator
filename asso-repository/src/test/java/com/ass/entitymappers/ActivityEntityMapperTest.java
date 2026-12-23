package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.entities.ActivityEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityEntityMapperTest {

    private static final Activity ACTIVITY = ActivityBuilder.builder()
            .id(4L)
            .name("maimai")
            .capacity(2)
            .minimumCycleSeconds(60)
            .coinsPerCycle(500)
            .enabled(false)
            .build();

    @InjectMocks
    private ActivityEntityMapper activityEntityMapper;

    @Test
    void toDomainCopiesEveryField() {
        ActivityEntity activityEntity = ActivityEntity.builder()
                .name("maimai")
                .capacity(2)
                .minimumCycleSeconds(60)
                .coinsPerCycle(500)
                .enabled(false)
                .build();
        activityEntity.setId(4L);

        assertThat(activityEntityMapper.toDomain(activityEntity))
                .usingRecursiveComparison()
                .isEqualTo(ACTIVITY);
    }

    @Test
    void toEntityCopiesTheEditableFieldsOfANewActivity() {
        ActivityEntity expected = ActivityEntity.builder()
                .name("maimai")
                .capacity(2)
                .minimumCycleSeconds(60)
                .coinsPerCycle(500)
                .enabled(false)
                .build();

        assertThat(activityEntityMapper.toEntity(ACTIVITY))
                .usingRecursiveComparison()
                .isEqualTo(expected);
    }

    @Test
    void copyToEntityKeepsTheLoadedIdAndTimestamps() {
        Instant created = Instant.parse("2026-12-01T10:00:00Z");
        ActivityEntity loaded = ActivityEntity.builder().name("old").capacity(1).build();
        loaded.setId(4L);
        loaded.setCreated(created);

        activityEntityMapper.copyToEntity(ACTIVITY, loaded);

        assertThat(loaded.getId()).isEqualTo(4L);
        assertThat(loaded.getCreated()).isEqualTo(created);
        assertThat(activityEntityMapper.toDomain(loaded))
                .usingRecursiveComparison()
                .isEqualTo(ACTIVITY);
    }
}
