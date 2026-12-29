package com.ass.entitymappers;

import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsBuilder;
import com.ass.entities.GachaSettingsEntity;
import org.springframework.stereotype.Component;

@Component
public class GachaSettingsEntityMapper {

    public GachaSettings toDomain(GachaSettingsEntity gachaSettingsEntity) {
        return GachaSettingsBuilder.builder()
                .pullPrice(gachaSettingsEntity.getPullPrice())
                .maxWaitingCreations(gachaSettingsEntity.getMaxWaitingCreations())
                .prestigeBonusPercent(gachaSettingsEntity.getPrestigeBonusPercent())
                .maxBonusPrestiges(gachaSettingsEntity.getMaxBonusPrestiges())
                .nsfwPicturesAllowed(gachaSettingsEntity.isNsfwPicturesAllowed())
                .build();
    }

    /** Copies every field onto a new or loaded row, keeping its id and timestamps. */
    public void copyToEntity(GachaSettings gachaSettings, GachaSettingsEntity gachaSettingsEntity) {
        gachaSettingsEntity.setPullPrice(gachaSettings.pullPrice());
        gachaSettingsEntity.setMaxWaitingCreations(gachaSettings.maxWaitingCreations());
        gachaSettingsEntity.setPrestigeBonusPercent(gachaSettings.prestigeBonusPercent());
        gachaSettingsEntity.setMaxBonusPrestiges(gachaSettings.maxBonusPrestiges());
        gachaSettingsEntity.setNsfwPicturesAllowed(gachaSettings.nsfwPicturesAllowed());
    }
}
