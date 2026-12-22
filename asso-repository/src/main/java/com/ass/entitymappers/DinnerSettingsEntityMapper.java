package com.ass.entitymappers;

import com.ass.domain.dinner.DinnerSettings;
import com.ass.domain.dinner.DinnerSettingsBuilder;
import com.ass.entities.DinnerSettingsEntity;
import org.springframework.stereotype.Component;

@Component
public class DinnerSettingsEntityMapper {

    public DinnerSettings toDomain(DinnerSettingsEntity dinnerSettingsEntity) {
        return DinnerSettingsBuilder.builder()
                .votingMinutes(dinnerSettingsEntity.getVotingMinutes())
                .orderingMinutes(dinnerSettingsEntity.getOrderingMinutes())
                .build();
    }

    /** Copies every field onto a new or loaded row, keeping its id and timestamps. */
    public void copyToEntity(DinnerSettings dinnerSettings, DinnerSettingsEntity dinnerSettingsEntity) {
        dinnerSettingsEntity.setVotingMinutes(dinnerSettings.votingMinutes());
        dinnerSettingsEntity.setOrderingMinutes(dinnerSettings.orderingMinutes());
    }
}
