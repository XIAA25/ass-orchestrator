package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsBuilder;
import com.ass.entities.GachaSettingsEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GachaSettingsEntityMapperTest {

    @InjectMocks
    private GachaSettingsEntityMapper gachaSettingsEntityMapper;

    @Test
    void everyFieldSurvivesTheRoundTrip() {
        GachaSettings gachaSettings = GachaSettingsBuilder.builder()
                .pullPrice(100)
                .maxWaitingCreations(10)
                .prestigeBonusPercent(1)
                .maxBonusPrestiges(200)
                .nsfwPicturesAllowed(true)
                .build();
        GachaSettingsEntity gachaSettingsEntity = new GachaSettingsEntity();

        gachaSettingsEntityMapper.copyToEntity(gachaSettings, gachaSettingsEntity);

        assertThat(gachaSettingsEntityMapper.toDomain(gachaSettingsEntity))
                .usingRecursiveComparison()
                .isEqualTo(gachaSettings);
    }
}
