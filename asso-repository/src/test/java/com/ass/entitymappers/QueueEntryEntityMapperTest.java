package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.domain.queue.QueueEntryStatus;
import com.ass.entities.QueueEntryEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QueueEntryEntityMapperTest {

    private static final Instant EXPIRES = Instant.parse("2026-12-21T20:02:00Z");
    private static final QueueEntry ENTRY = QueueEntryBuilder.builder()
            .id(7L)
            .activityId(1L)
            .userId(100L)
            .status(QueueEntryStatus.OFFERED)
            .position(3)
            .skipCount(2)
            .prioritized(true)
            .offerExpiresAt(EXPIRES)
            .build();

    @InjectMocks
    private QueueEntryEntityMapper queueEntryEntityMapper;

    @Test
    void toDomainCopiesEveryField() {
        QueueEntryEntity queueEntryEntity = QueueEntryEntity.builder()
                .activityId(1L)
                .userId(100L)
                .status(QueueEntryStatus.OFFERED)
                .position(3)
                .skipCount(2)
                .prioritized(true)
                .offerExpiresAt(EXPIRES)
                .build();
        queueEntryEntity.setId(7L);

        assertThat(queueEntryEntityMapper.toDomain(queueEntryEntity))
                .usingRecursiveComparison()
                .isEqualTo(ENTRY);
    }

    @Test
    void toEntityCopiesEveryFieldExceptTheId() {
        QueueEntryEntity expected = QueueEntryEntity.builder()
                .activityId(1L)
                .userId(100L)
                .status(QueueEntryStatus.OFFERED)
                .position(3)
                .skipCount(2)
                .prioritized(true)
                .offerExpiresAt(EXPIRES)
                .build();

        assertThat(queueEntryEntityMapper.toEntity(ENTRY))
                .usingRecursiveComparison()
                .isEqualTo(expected);
    }

    @Test
    void copyToEntityKeepsTheLoadedIdAndCreationTime() {
        Instant created = Instant.parse("2026-12-21T19:00:00Z");
        QueueEntryEntity loaded =
                QueueEntryEntity.builder().status(QueueEntryStatus.WAITING).build();
        loaded.setId(7L);
        loaded.setCreated(created);

        queueEntryEntityMapper.copyToEntity(ENTRY, loaded);

        assertThat(loaded.getCreated()).isEqualTo(created);
        assertThat(queueEntryEntityMapper.toDomain(loaded))
                .usingRecursiveComparison()
                .isEqualTo(ENTRY);
    }
}
