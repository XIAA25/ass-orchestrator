package com.ass.dtomappers;

import com.ass.domain.queue.Board;
import com.ass.domain.queue.BoardActivity;
import com.ass.domain.queue.QueuePlayer;
import com.ass.dto.BoardActivityDto;
import com.ass.dto.BoardActivityDtoBuilder;
import com.ass.dto.BoardDto;
import com.ass.dto.BoardDtoBuilder;
import com.ass.dto.QueuePlayerDto;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class BoardDtoMapper {

    @Autowired
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @Autowired
    private QueuePlayerDtoMapper queuePlayerDtoMapper;

    @Autowired
    private QueueSettingsDtoMapper queueSettingsDtoMapper;

    public BoardDto toDto(Board board) {
        return BoardDtoBuilder.builder()
                .now(board.now())
                .pausedSince(board.pausedSince())
                .session(board.session() == null ? null : arcadeSessionDtoMapper.toDto(board.session()))
                .activities(board.activities().stream().map(this::toDto).toList())
                .queueSettings(queueSettingsDtoMapper.toDto(board.queueSettings()))
                .build();
    }

    private BoardActivityDto toDto(BoardActivity boardActivity) {
        return BoardActivityDtoBuilder.builder()
                .id(boardActivity.id())
                .name(boardActivity.name())
                .capacity(boardActivity.capacity())
                .coinsPerCycle(boardActivity.coinsPerCycle())
                .playing(toDtos(boardActivity.playing()))
                .offered(toDtos(boardActivity.offered()))
                .waiting(toDtos(boardActivity.waiting()))
                .build();
    }

    private List<QueuePlayerDto> toDtos(List<QueuePlayer> players) {
        return players.stream().map(queuePlayerDtoMapper::toDto).toList();
    }
}
