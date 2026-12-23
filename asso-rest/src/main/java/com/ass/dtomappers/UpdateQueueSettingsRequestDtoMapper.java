package com.ass.dtomappers;

import com.ass.domain.queue.QueueSettings;
import com.ass.domain.queue.QueueSettingsBuilder;
import com.ass.dto.UpdateQueueSettingsRequestDto;
import org.springframework.stereotype.Component;

// Request-only DTO: maps inbound only. Its fields are required (@NotNull), so unboxing is safe.
@Component
public class UpdateQueueSettingsRequestDtoMapper {

    public QueueSettings toDomain(UpdateQueueSettingsRequestDto updateQueueSettingsRequestDto) {
        return QueueSettingsBuilder.builder()
                .turnOfferSeconds(updateQueueSettingsRequestDto.turnOfferSeconds())
                .crossActivityTurnOfferSeconds(updateQueueSettingsRequestDto.crossActivityTurnOfferSeconds())
                .courtesyCooldownSeconds(updateQueueSettingsRequestDto.courtesyCooldownSeconds())
                .maxCatchUpCycles(updateQueueSettingsRequestDto.maxCatchUpCycles())
                .coinsPerCycle(updateQueueSettingsRequestDto.coinsPerCycle())
                .build();
    }
}
