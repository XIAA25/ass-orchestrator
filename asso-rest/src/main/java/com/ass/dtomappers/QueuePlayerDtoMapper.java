package com.ass.dtomappers;

import com.ass.domain.queue.QueuePlayer;
import com.ass.dto.QueuePlayerDto;
import com.ass.dto.QueuePlayerDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class QueuePlayerDtoMapper {

    public QueuePlayerDto toDto(QueuePlayer queuePlayer) {
        return QueuePlayerDtoBuilder.builder()
                .userId(queuePlayer.userId())
                .username(queuePlayer.username())
                .skipCount(queuePlayer.skipCount())
                .offerExpiresAt(queuePlayer.offerExpiresAt())
                .playStartedAt(queuePlayer.playStartedAt())
                .cycles(queuePlayer.cycles())
                .forgivenCycles(queuePlayer.forgivenCycles())
                .catchUps(queuePlayer.catchUps())
                .prioritized(queuePlayer.prioritized())
                .build();
    }
}
