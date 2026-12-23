package com.ass.repositories;

import com.ass.domain.gacha.GachaSettings;
import com.ass.entities.GachaSettingsEntity;
import com.ass.entitymappers.GachaSettingsEntityMapper;
import com.ass.genericrepositories.GachaSettingsCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class GachaSettingsRepositoryImpl implements GachaSettingsCoreRepository {

    @Autowired
    private GachaSettingsRepository gachaSettingsRepository;

    @Autowired
    private GachaSettingsEntityMapper gachaSettingsEntityMapper;

    @Override
    public GachaSettings find() {
        return gachaSettingsEntityMapper.toDomain(theRow());
    }

    @Override
    public GachaSettings save(GachaSettings gachaSettings) {
        GachaSettingsEntity gachaSettingsEntity = theRow();
        gachaSettingsEntityMapper.copyToEntity(gachaSettings, gachaSettingsEntity);
        return gachaSettingsEntityMapper.toDomain(gachaSettingsRepository.save(gachaSettingsEntity));
    }

    private GachaSettingsEntity theRow() {
        return gachaSettingsRepository.findAllInOrder().stream()
                .findFirst()
                .orElseThrow(
                        () -> new IllegalStateException("The gacha settings row is missing: migration V23 creates it"));
    }
}
