package com.ass.dtomappers;

import com.ass.domain.queue.QueueSettings;
import com.ass.dto.QueueSettingsDto;
import com.ass.dto.QueueSettingsDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class QueueSettingsDtoMapper {

    public QueueSettingsDto toDto(QueueSettings queueSettings) {
        return QueueSettingsDtoBuilder.builder()
                .turnOfferSeconds(queueSettings.turnOfferSeconds())
                .crossActivityTurnOfferSeconds(queueSettings.crossActivityTurnOfferSeconds())
                .courtesyCooldownSeconds(queueSettings.courtesyCooldownSeconds())
                .maxCatchUpCycles(queueSettings.maxCatchUpCycles())
                .coinsPerCycle(queueSettings.coinsPerCycle())
                .build();
    }
}
