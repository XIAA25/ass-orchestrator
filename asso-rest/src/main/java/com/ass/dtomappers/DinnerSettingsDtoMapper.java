package com.ass.dtomappers;

import com.ass.domain.dinner.DinnerSettings;
import com.ass.domain.dinner.DinnerSettingsBuilder;
import com.ass.dto.DinnerSettingsDto;
import com.ass.dto.DinnerSettingsDtoBuilder;
import com.ass.dto.UpdateDinnerSettingsRequestDto;
import org.springframework.stereotype.Component;

@Component
public class DinnerSettingsDtoMapper {

    public DinnerSettingsDto toDto(DinnerSettings dinnerSettings) {
        return DinnerSettingsDtoBuilder.builder()
                .votingMinutes(dinnerSettings.votingMinutes())
                .orderingMinutes(dinnerSettings.orderingMinutes())
                .build();
    }

    public DinnerSettings toDomain(UpdateDinnerSettingsRequestDto updateDinnerSettingsRequestDto) {
        return DinnerSettingsBuilder.builder()
                .votingMinutes(updateDinnerSettingsRequestDto.votingMinutes())
                .orderingMinutes(updateDinnerSettingsRequestDto.orderingMinutes())
                .build();
    }
}
