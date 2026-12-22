package com.ass.repositories;

import com.ass.domain.queue.QueueSettings;
import com.ass.entities.QueueSettingsEntity;
import com.ass.entitymappers.QueueSettingsEntityMapper;
import com.ass.genericrepositories.QueueSettingsCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class QueueSettingsRepositoryImpl implements QueueSettingsCoreRepository {

    @Autowired
    private QueueSettingsRepository queueSettingsRepository;

    @Autowired
    private QueueSettingsEntityMapper queueSettingsEntityMapper;

    @Override
    public QueueSettings find() {
        return queueSettingsEntityMapper.toDomain(theRow());
    }

    @Override
    public QueueSettings save(QueueSettings queueSettings) {
        QueueSettingsEntity queueSettingsEntity = theRow();
        queueSettingsEntityMapper.copyToEntity(queueSettings, queueSettingsEntity);
        return queueSettingsEntityMapper.toDomain(queueSettingsRepository.save(queueSettingsEntity));
    }

    private QueueSettingsEntity theRow() {
        return queueSettingsRepository.findAllInOrder().stream()
                .findFirst()
                .orElseThrow(
                        () -> new IllegalStateException("The queue settings row is missing: migration V9 creates it"));
    }
}
