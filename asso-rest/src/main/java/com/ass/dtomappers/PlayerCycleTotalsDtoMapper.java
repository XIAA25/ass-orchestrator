package com.ass.dtomappers;

import com.ass.domain.queue.PlayerCycleTotals;
import com.ass.dto.PlayerCycleTotalsDto;
import com.ass.dto.PlayerCycleTotalsDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class PlayerCycleTotalsDtoMapper {

    public PlayerCycleTotalsDto toDto(PlayerCycleTotals playerCycleTotals) {
        return PlayerCycleTotalsDtoBuilder.builder()
                .userId(playerCycleTotals.userId())
                .username(playerCycleTotals.username())
                .activityId(playerCycleTotals.activityId())
                .activityName(playerCycleTotals.activityName())
                .cycles(playerCycleTotals.cycles())
                .playedSeconds(playerCycleTotals.playedSeconds())
                .build();
    }
}
