package com.ass.dtomappers;

import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsBuilder;
import com.ass.domain.gacha.GachaSettingsOverview;
import com.ass.dto.GachaSettingsDto;
import com.ass.dto.GachaSettingsDtoBuilder;
import com.ass.dto.UpdateGachaSettingsRequestDto;
import org.springframework.stereotype.Component;

@Component
public class GachaSettingsDtoMapper {

    public GachaSettingsDto toDto(GachaSettingsOverview gachaSettingsOverview) {
        GachaSettings gachaSettings = gachaSettingsOverview.gachaSettings();
        return GachaSettingsDtoBuilder.builder()
                .pullPrice(gachaSettings.pullPrice())
                .maxWaitingCreations(gachaSettings.maxWaitingCreations())
                .prestigeBonusPercent(gachaSettings.prestigeBonusPercent())
                .maxBonusPrestiges(gachaSettings.maxBonusPrestiges())
                .nsfwPicturesAllowed(gachaSettings.nsfwPicturesAllowed())
                .averageDuplicateReturn(gachaSettingsOverview.averageDuplicateReturn())
                .build();
    }

    public GachaSettings toDomain(UpdateGachaSettingsRequestDto updateGachaSettingsRequestDto) {
        return GachaSettingsBuilder.builder()
                .pullPrice(updateGachaSettingsRequestDto.pullPrice())
                .maxWaitingCreations(updateGachaSettingsRequestDto.maxWaitingCreations())
                .prestigeBonusPercent(updateGachaSettingsRequestDto.prestigeBonusPercent())
                .maxBonusPrestiges(updateGachaSettingsRequestDto.maxBonusPrestiges())
                .nsfwPicturesAllowed(updateGachaSettingsRequestDto.nsfwPicturesAllowed())
                .build();
    }
}
