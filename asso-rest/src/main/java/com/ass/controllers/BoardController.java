package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.BoardDto;
import com.ass.dtomappers.BoardDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Board", description = "Everything the main screen shows, in one request")
public class BoardController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private BoardDtoMapper boardDtoMapper;

    @GetMapping("/api/board")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Every activity that is on with its queue, the pause, the session and the server's time",
            description =
                    "The activities come in the logged-in player's own order. Meant to be polled: its cost does not grow with the number of activities or players")
    public BoardDto getBoard() {
        return boardDtoMapper.toDto(
                queueFacade.getBoard(currentUserContextHolder.getCurrentUser().id()));
    }
}
