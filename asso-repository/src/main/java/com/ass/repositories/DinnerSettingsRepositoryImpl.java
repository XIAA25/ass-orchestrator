package com.ass.repositories;

import com.ass.domain.dinner.DinnerSettings;
import com.ass.entities.DinnerSettingsEntity;
import com.ass.entitymappers.DinnerSettingsEntityMapper;
import com.ass.genericrepositories.DinnerSettingsCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class DinnerSettingsRepositoryImpl implements DinnerSettingsCoreRepository {

    @Autowired
    private DinnerSettingsRepository dinnerSettingsRepository;

    @Autowired
    private DinnerSettingsEntityMapper dinnerSettingsEntityMapper;

    @Override
    public DinnerSettings find() {
        return dinnerSettingsEntityMapper.toDomain(theRow());
    }

    @Override
    public DinnerSettings save(DinnerSettings dinnerSettings) {
        DinnerSettingsEntity dinnerSettingsEntity = theRow();
        dinnerSettingsEntityMapper.copyToEntity(dinnerSettings, dinnerSettingsEntity);
        return dinnerSettingsEntityMapper.toDomain(dinnerSettingsRepository.save(dinnerSettingsEntity));
    }

    private DinnerSettingsEntity theRow() {
        return dinnerSettingsRepository.findAllInOrder().stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("The dinner settings row is missing: migration V14 creates it"));
    }
}
