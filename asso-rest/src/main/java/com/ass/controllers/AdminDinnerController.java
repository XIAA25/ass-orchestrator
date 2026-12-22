package com.ass.controllers;

import com.ass.dto.CreateRestaurantRequestDto;
import com.ass.dto.DinnerSettingsDto;
import com.ass.dto.DinnerVisibilityRequestDto;
import com.ass.dto.RestaurantDto;
import com.ass.dto.UpdateDinnerSettingsRequestDto;
import com.ass.dto.UpdateRestaurantRequestDto;
import com.ass.dtomappers.DinnerSettingsDtoMapper;
import com.ass.dtomappers.RestaurantDtoMapper;
import com.ass.facades.DinnerFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Dinner (admin)", description = "Run the dinner poll, manage the restaurants and the time per phase")
public class AdminDinnerController {

    @Autowired
    private DinnerFacade dinnerFacade;

    @Autowired
    private RestaurantDtoMapper restaurantDtoMapper;

    @Autowired
    private DinnerSettingsDtoMapper dinnerSettingsDtoMapper;

    @PostMapping("/dinner/start")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Start a poll with every restaurant that is on")
    public void startPoll() {
        dinnerFacade.startPoll();
    }

    @PostMapping("/dinner/close-voting")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "End voting now; ordering gets its full time from now")
    public void closeVoting() {
        dinnerFacade.closeVoting();
    }

    @PostMapping("/dinner/close-ordering")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "End ordering now")
    public void closeOrdering() {
        dinnerFacade.closeOrdering();
    }

    @PutMapping("/dinner/visibility")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Hide the poll from players, or show it again")
    public void updateVisibility(@Valid @RequestBody DinnerVisibilityRequestDto dinnerVisibilityRequestDto) {
        dinnerFacade.setHidden(dinnerVisibilityRequestDto.hidden());
    }

    @GetMapping("/restaurants")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Every restaurant, on or off, sorted by name")
    public List<RestaurantDto> listRestaurants() {
        return dinnerFacade.listRestaurants().stream()
                .map(restaurantDtoMapper::toDto)
                .toList();
    }

    @PostMapping("/restaurants")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a restaurant; it starts on")
    public RestaurantDto createRestaurant(@Valid @RequestBody CreateRestaurantRequestDto createRestaurantRequestDto) {
        return restaurantDtoMapper.toDto(
                dinnerFacade.createRestaurant(restaurantDtoMapper.toDomain(createRestaurantRequestDto)));
    }

    @PutMapping("/restaurants/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Replace a restaurant's name, map link and on/off flag; a poll already started is not affected")
    public RestaurantDto updateRestaurant(
            @PathVariable long id, @Valid @RequestBody UpdateRestaurantRequestDto updateRestaurantRequestDto) {
        return restaurantDtoMapper.toDto(
                dinnerFacade.updateRestaurant(restaurantDtoMapper.toDomain(id, updateRestaurantRequestDto)));
    }

    @GetMapping("/settings/dinner")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "The dinner settings")
    public DinnerSettingsDto getSettings() {
        return dinnerSettingsDtoMapper.toDto(dinnerFacade.getSettings());
    }

    @PutMapping("/settings/dinner")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace the dinner settings; they apply from the next poll")
    public DinnerSettingsDto updateSettings(
            @Valid @RequestBody UpdateDinnerSettingsRequestDto updateDinnerSettingsRequestDto) {
        return dinnerSettingsDtoMapper.toDto(
                dinnerFacade.updateSettings(dinnerSettingsDtoMapper.toDomain(updateDinnerSettingsRequestDto)));
    }
}
