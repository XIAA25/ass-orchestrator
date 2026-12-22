package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsBuilder;
import com.ass.entities.AchievementSettingsEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AchievementSettingsEntityMapperTest {

    @InjectMocks
    private AchievementSettingsEntityMapper achievementSettingsEntityMapper;

    @Test
    void everyFieldSurvivesTheRoundTrip() {
        AchievementSettings achievementSettings = AchievementSettingsBuilder.builder()
                .prestigeThreshold(8)
                .prestigeReward(500)
                .build();
        AchievementSettingsEntity achievementSettingsEntity = new AchievementSettingsEntity();

        achievementSettingsEntityMapper.copyToEntity(achievementSettings, achievementSettingsEntity);

        assertThat(achievementSettingsEntityMapper.toDomain(achievementSettingsEntity))
                .usingRecursiveComparison()
                .isEqualTo(achievementSettings);
    }
}
