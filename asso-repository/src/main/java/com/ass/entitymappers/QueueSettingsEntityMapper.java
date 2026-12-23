package com.ass.entitymappers;

import com.ass.domain.queue.QueueSettings;
import com.ass.domain.queue.QueueSettingsBuilder;
import com.ass.entities.QueueSettingsEntity;
import org.springframework.stereotype.Component;

// The settings row always exists, so there is no toEntity: changes are copied onto the loaded row.
@Component
public class QueueSettingsEntityMapper {

    public QueueSettings toDomain(QueueSettingsEntity queueSettingsEntity) {
        return QueueSettingsBuilder.builder()
                .turnOfferSeconds(queueSettingsEntity.getTurnOfferSeconds())
                .crossActivityTurnOfferSeconds(queueSettingsEntity.getCrossActivityTurnOfferSeconds())
                .courtesyCooldownSeconds(queueSettingsEntity.getCourtesyCooldownSeconds())
                .maxCatchUpCycles(queueSettingsEntity.getMaxCatchUpCycles())
                .coinsPerCycle(queueSettingsEntity.getCoinsPerCycle())
                .build();
    }

    /** Copies every field onto the loaded row, keeping its id and timestamps. */
    public void copyToEntity(QueueSettings queueSettings, QueueSettingsEntity queueSettingsEntity) {
        queueSettingsEntity.setTurnOfferSeconds(queueSettings.turnOfferSeconds());
        queueSettingsEntity.setCrossActivityTurnOfferSeconds(queueSettings.crossActivityTurnOfferSeconds());
        queueSettingsEntity.setCourtesyCooldownSeconds(queueSettings.courtesyCooldownSeconds());
        queueSettingsEntity.setMaxCatchUpCycles(queueSettings.maxCatchUpCycles());
        queueSettingsEntity.setCoinsPerCycle(queueSettings.coinsPerCycle());
    }
}
