package com.ass.repositories;

import com.ass.domain.achievement.AchievementSettings;
import com.ass.entities.AchievementSettingsEntity;
import com.ass.entitymappers.AchievementSettingsEntityMapper;
import com.ass.genericrepositories.AchievementSettingsCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class AchievementSettingsRepositoryImpl implements AchievementSettingsCoreRepository {

    @Autowired
    private AchievementSettingsRepository achievementSettingsRepository;

    @Autowired
    private AchievementSettingsEntityMapper achievementSettingsEntityMapper;

    @Override
    public AchievementSettings find() {
        return achievementSettingsEntityMapper.toDomain(theRow());
    }

    @Override
    public AchievementSettings save(AchievementSettings achievementSettings) {
        AchievementSettingsEntity achievementSettingsEntity = theRow();
        achievementSettingsEntityMapper.copyToEntity(achievementSettings, achievementSettingsEntity);
        return achievementSettingsEntityMapper.toDomain(achievementSettingsRepository.save(achievementSettingsEntity));
    }

    private AchievementSettingsEntity theRow() {
        return achievementSettingsRepository.findAllInOrder().stream()
                .findFirst()
                .orElseThrow(() ->
                        new IllegalStateException("The achievement settings row is missing: migration V17 creates it"));
    }
}
