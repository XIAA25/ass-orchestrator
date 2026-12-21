package com.ass.entitymappers;

import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.entities.ArcadeSessionEntity;
import org.springframework.stereotype.Component;

@Component
public class ArcadeSessionEntityMapper {

    public ArcadeSession toDomain(ArcadeSessionEntity arcadeSessionEntity) {
        return ArcadeSessionBuilder.builder()
                .id(arcadeSessionEntity.getId())
                .startedAt(arcadeSessionEntity.getStartedAt())
                .endedAt(arcadeSessionEntity.getEndedAt())
                .build();
    }

    /** For a new session (null id). */
    public ArcadeSessionEntity toEntity(ArcadeSession arcadeSession) {
        ArcadeSessionEntity arcadeSessionEntity = new ArcadeSessionEntity();
        copyToEntity(arcadeSession, arcadeSessionEntity);
        return arcadeSessionEntity;
    }

    /** Copies every field except the id onto an entity loaded from the database, keeping its timestamps. */
    public void copyToEntity(ArcadeSession arcadeSession, ArcadeSessionEntity arcadeSessionEntity) {
        arcadeSessionEntity.setStartedAt(arcadeSession.startedAt());
        arcadeSessionEntity.setEndedAt(arcadeSession.endedAt());
    }
}
