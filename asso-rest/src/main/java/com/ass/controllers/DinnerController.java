package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.domain.user.Role;
import com.ass.dto.DinnerDto;
import com.ass.dto.DinnerOrderRequestDto;
import com.ass.dto.DinnerVoteRequestDto;
import com.ass.dtomappers.DinnerDtoMapper;
import com.ass.facades.DinnerFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dinner")
@Tag(name = "Dinner", description = "Vote for a restaurant, then order from the best two")
public class DinnerController {

    @Autowired
    private DinnerFacade dinnerFacade;

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private DinnerDtoMapper dinnerDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "The newest dinner poll with its points, votes and orders, and the server's time",
            description = "A hidden poll only shows to admins. Meant to be polled")
    public DinnerDto getDinner() {
        return dinnerDtoMapper.toDto(
                dinnerFacade.getDinner(currentUserContextHolder.getCurrentUser().role() == Role.ADMIN));
    }

    @PutMapping("/vote")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Vote, or change one's vote, while voting is open")
    public void vote(@Valid @RequestBody DinnerVoteRequestDto dinnerVoteRequestDto) {
        dinnerFacade.vote(currentUserContextHolder.getCurrentUser().id(), dinnerVoteRequestDto.restaurantIds());
    }

    @PutMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Order, or change one's order, while ordering is open; also without having voted")
    public void order(@Valid @RequestBody DinnerOrderRequestDto dinnerOrderRequestDto) {
        dinnerFacade.order(
                currentUserContextHolder.getCurrentUser().id(),
                dinnerOrderRequestDto.restaurantId(),
                dinnerOrderRequestDto.text());
    }

    @PutMapping("/opt-out")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Want no food; voting or ordering afterwards undoes it")
    public void optOut() {
        dinnerFacade.optOut(currentUserContextHolder.getCurrentUser().id());
    }
}
