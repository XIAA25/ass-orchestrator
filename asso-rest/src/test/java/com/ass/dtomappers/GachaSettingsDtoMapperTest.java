package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsBuilder;
import com.ass.domain.gacha.GachaSettingsOverviewBuilder;
import com.ass.dto.GachaSettingsDtoBuilder;
import com.ass.dto.UpdateGachaSettingsRequestDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GachaSettingsDtoMapperTest {

    private static final GachaSettings SETTINGS = GachaSettingsBuilder.builder()
            .pullPrice(100)
            .maxWaitingCreations(10)
            .prestigeBonusPercent(1)
            .maxBonusPrestiges(200)
            .nsfwPicturesAllowed(true)
            .build();

    @InjectMocks
    private GachaSettingsDtoMapper gachaSettingsDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(gachaSettingsDtoMapper.toDto(GachaSettingsOverviewBuilder.builder()
                        .gachaSettings(SETTINGS)
                        .averageDuplicateReturn(37.6)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(GachaSettingsDtoBuilder.builder()
                        .pullPrice(100)
                        .maxWaitingCreations(10)
                        .prestigeBonusPercent(1)
                        .maxBonusPrestiges(200)
                        .nsfwPicturesAllowed(true)
                        .averageDuplicateReturn(37.6)
                        .build());
    }

    @Test
    void toDomainCopiesEveryField() {
        assertThat(gachaSettingsDtoMapper.toDomain(UpdateGachaSettingsRequestDtoBuilder.builder()
                        .pullPrice(100)
                        .maxWaitingCreations(10)
                        .prestigeBonusPercent(1)
                        .maxBonusPrestiges(200)
                        .nsfwPicturesAllowed(true)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(SETTINGS);
    }
}
