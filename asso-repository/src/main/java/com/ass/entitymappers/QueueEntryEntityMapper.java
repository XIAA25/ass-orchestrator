package com.ass.entitymappers;

import com.ass.domain.queue.QueueEntry;
import com.ass.domain.queue.QueueEntryBuilder;
import com.ass.entities.QueueEntryEntity;
import org.springframework.stereotype.Component;

@Component
public class QueueEntryEntityMapper {

    public QueueEntry toDomain(QueueEntryEntity queueEntryEntity) {
        return QueueEntryBuilder.builder()
                .id(queueEntryEntity.getId())
                .activityId(queueEntryEntity.getActivityId())
                .userId(queueEntryEntity.getUserId())
                .status(queueEntryEntity.getStatus())
                .position(queueEntryEntity.getPosition())
                .skipCount(queueEntryEntity.getSkipCount())
                .prioritized(queueEntryEntity.isPrioritized())
                .offerExpiresAt(queueEntryEntity.getOfferExpiresAt())
                .playStartedAt(queueEntryEntity.getPlayStartedAt())
                .build();
    }

    /** For a new entry (null id). */
    public QueueEntryEntity toEntity(QueueEntry queueEntry) {
        QueueEntryEntity queueEntryEntity = new QueueEntryEntity();
        copyToEntity(queueEntry, queueEntryEntity);
        return queueEntryEntity;
    }

    /** Copies every field except the id onto an entity loaded from the database, keeping its timestamps. */
    public void copyToEntity(QueueEntry queueEntry, QueueEntryEntity queueEntryEntity) {
        queueEntryEntity.setActivityId(queueEntry.activityId());
        queueEntryEntity.setUserId(queueEntry.userId());
        queueEntryEntity.setStatus(queueEntry.status());
        queueEntryEntity.setPosition(queueEntry.position());
        queueEntryEntity.setSkipCount(queueEntry.skipCount());
        queueEntryEntity.setPrioritized(queueEntry.prioritized());
        queueEntryEntity.setOfferExpiresAt(queueEntry.offerExpiresAt());
        queueEntryEntity.setPlayStartedAt(queueEntry.playStartedAt());
    }
}
