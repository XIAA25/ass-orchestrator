package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.ChangePasswordRequestDto;
import com.ass.dto.DiscordSettingsDto;
import com.ass.dto.DiscordSettingsDtoBuilder;
import com.ass.dto.UpdateDiscordSettingsRequestDto;
import com.ass.dto.UpdateMetaGameRequestDto;
import com.ass.dto.UserDto;
import com.ass.dtomappers.UserDtoMapper;
import com.ass.genericrepositories.DiscordMessenger;
import com.ass.services.AuthenticationService;
import com.ass.services.MetaGameService;
import com.ass.services.UserService;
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
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private UserService userService;

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private MetaGameService metaGameService;

    @Autowired
    private DiscordMessenger discordMessenger;

    @Autowired
    private UserDtoMapper userDtoMapper;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "The logged-in user")
    public UserDto getCurrentUser() {
        return userDtoMapper.toDto(currentUserContextHolder.getCurrentUser());
    }

    @PutMapping("/me/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Change one's own password, giving the current one. Not for admins: 409")
    public void changePassword(@Valid @RequestBody ChangePasswordRequestDto changePasswordRequestDto) {
        authenticationService.changePassword(
                currentUserContextHolder.getCurrentUser().id(),
                changePasswordRequestDto.currentPassword(),
                changePasswordRequestDto.newPassword());
    }

    @GetMapping("/me/discord")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Where the logged-in user gets Discord messages; nobody else can read it")
    public DiscordSettingsDto getDiscordSettings() {
        return DiscordSettingsDtoBuilder.builder()
                .available(discordMessenger.isAvailable())
                .discordUserId(userService
                        .findDiscordUserId(
                                currentUserContextHolder.getCurrentUser().id())
                        .orElse(null))
                .build();
    }

    @PutMapping("/me/discord")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Turn Discord messages on (with one's own Discord user id) or off (null)")
    public void updateDiscordSettings(@RequestBody UpdateDiscordSettingsRequestDto updateDiscordSettingsRequestDto) {
        userService.updateDiscordUserId(
                currentUserContextHolder.getCurrentUser().id(), updateDiscordSettingsRequestDto.discordUserId());
    }

    @PutMapping("/me/meta-game")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Switch the meta-game (gacha and achievements together) on or off for oneself")
    public void updateMetaGame(@Valid @RequestBody UpdateMetaGameRequestDto updateMetaGameRequestDto) {
        metaGameService.updateOptIn(
                currentUserContextHolder.getCurrentUser().id(), updateMetaGameRequestDto.metaGameOptIn());
    }
}
