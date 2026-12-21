package com.ass.repositories;

import com.ass.domain.queue.ArcadeSession;
import com.ass.entities.ArcadeSessionEntity;
import com.ass.entitymappers.ArcadeSessionEntityMapper;
import com.ass.exceptions.ArcadeSessionNotFoundException;
import com.ass.genericrepositories.ArcadeSessionCoreRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class ArcadeSessionRepositoryImpl implements ArcadeSessionCoreRepository {

    @Autowired
    private ArcadeSessionRepository arcadeSessionRepository;

    @Autowired
    private ArcadeSessionEntityMapper arcadeSessionEntityMapper;

    @Override
    public Optional<ArcadeSession> findRunning() {
        return arcadeSessionRepository.findRunning().map(arcadeSessionEntityMapper::toDomain);
    }

    @Override
    public Optional<ArcadeSession> findById(long id) {
        return arcadeSessionRepository.findById(id).map(arcadeSessionEntityMapper::toDomain);
    }

    @Override
    public List<ArcadeSession> findAll() {
        return arcadeSessionRepository.findAllNewestFirst().stream()
                .map(arcadeSessionEntityMapper::toDomain)
                .toList();
    }

    @Override
    public ArcadeSession save(ArcadeSession arcadeSession) {
        ArcadeSessionEntity arcadeSessionEntity;
        if (arcadeSession.id() == null) {
            arcadeSessionEntity = arcadeSessionEntityMapper.toEntity(arcadeSession);
        } else {
            arcadeSessionEntity = arcadeSessionRepository
                    .findById(arcadeSession.id())
                    .orElseThrow(() -> new ArcadeSessionNotFoundException(arcadeSession.id()));
            arcadeSessionEntityMapper.copyToEntity(arcadeSession, arcadeSessionEntity);
        }
        return arcadeSessionEntityMapper.toDomain(arcadeSessionRepository.saveAndFlush(arcadeSessionEntity));
    }
}
