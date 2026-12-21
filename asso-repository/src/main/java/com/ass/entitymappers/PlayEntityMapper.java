package com.ass.entitymappers;

import com.ass.domain.queue.Play;
import com.ass.entities.PlayEntity;
import org.springframework.stereotype.Component;

// Plays are only written so far: toDomain arrives with the first read (statistics, achievements).
@Component
public class PlayEntityMapper {

    public PlayEntity toEntity(Play play) {
        return PlayEntity.builder()
                .sessionId(play.sessionId())
                .activityId(play.activityId())
                .userId(play.userId())
                .startedAt(play.startedAt())
                .endedAt(play.endedAt())
                .playedSeconds(play.playedSeconds())
                .counted(play.counted())
                .endReason(play.endReason())
                .build();
    }
}
