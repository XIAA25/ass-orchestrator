package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsBuilder;
import com.ass.domain.achievement.AchievementSettingsOverviewBuilder;
import com.ass.dto.AchievementSettingsDtoBuilder;
import com.ass.dto.UpdateAchievementSettingsRequestDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AchievementSettingsDtoMapperTest {

    private static final AchievementSettings SETTINGS = AchievementSettingsBuilder.builder()
            .prestigeThreshold(8)
            .prestigeReward(500)
            .build();

    @InjectMocks
    private AchievementSettingsDtoMapper achievementSettingsDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(achievementSettingsDtoMapper.toDto(AchievementSettingsOverviewBuilder.builder()
                        .achievementSettings(SETTINGS)
                        .offeredPerRun(18)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(AchievementSettingsDtoBuilder.builder()
                        .prestigeThreshold(8)
                        .prestigeReward(500)
                        .offeredPerRun(18)
                        .build());
    }

    @Test
    void toDomainCopiesEveryField() {
        assertThat(achievementSettingsDtoMapper.toDomain(UpdateAchievementSettingsRequestDtoBuilder.builder()
                        .prestigeThreshold(8)
                        .prestigeReward(500)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(SETTINGS);
    }
}
