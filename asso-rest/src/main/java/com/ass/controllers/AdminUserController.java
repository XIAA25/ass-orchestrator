package com.ass.controllers;

import com.ass.domain.authentication.PasswordResetCode;
import com.ass.dto.GiveCoinsRequestDto;
import com.ass.dto.GiveCreationsRequestDto;
import com.ass.dto.GiveFreePullsRequestDto;
import com.ass.dto.PasswordResetCodeDto;
import com.ass.dto.PasswordResetCodeDtoBuilder;
import com.ass.dto.UserDto;
import com.ass.dtomappers.UserDtoMapper;
import com.ass.facades.GachaFacade;
import com.ass.services.AuthenticationService;
import com.ass.services.BanService;
import com.ass.services.UserService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Users (admin)")
public class AdminUserController {

    @Autowired
    private UserService userService;

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private BanService banService;

    @Autowired
    private GachaFacade gachaFacade;

    @Autowired
    private UserDtoMapper userDtoMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Every user, banned ones too, sorted by username")
    public List<UserDto> listUsers() {
        return userService.listUsers().stream().map(userDtoMapper::toDto).toList();
    }

    @PostMapping("/{userId}/ban")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Ban a player: they leave every queue and cannot log in until unbanned. Not for admins: 409",
            description = "Allowed at any time, also while the queues are paused or no session runs.")
    public UserDto ban(@PathVariable long userId) {
        return userDtoMapper.toDto(banService.ban(userId));
    }

    @PostMapping("/{userId}/unban")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Lift a ban: the player can log in and play again")
    public UserDto unban(@PathVariable long userId) {
        return userDtoMapper.toDto(banService.unban(userId));
    }

    @PostMapping("/{userId}/coins")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary =
                    "Give a player some of the arcade's currency. Not while banned or with the meta-game off: 409. Can't be undone")
    public void giveCoins(@PathVariable long userId, @Valid @RequestBody GiveCoinsRequestDto giveCoinsRequestDto) {
        gachaFacade.giveCoins(userId, giveCoinsRequestDto.amount());
    }

    @PostMapping("/{userId}/free-pulls")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Give a player free pulls. Not while banned or with the meta-game off: 409. Can't be undone",
            description = "They are used before the player's own currency.")
    public void giveFreePulls(
            @PathVariable long userId, @Valid @RequestBody GiveFreePullsRequestDto giveFreePullsRequestDto) {
        gachaFacade.giveFreePulls(userId, giveFreePullsRequestDto.amount());
    }

    @PostMapping("/{userId}/creations")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary =
                    "Let a player create items of a rarity. Not while banned or with the meta-game off: 409. Can't be undone",
            description = "It may take them past the limit of waiting creations; then they can't pull until below it.")
    public void giveCreations(
            @PathVariable long userId, @Valid @RequestBody GiveCreationsRequestDto giveCreationsRequestDto) {
        gachaFacade.giveCreations(userId, giveCreationsRequestDto.rarityId(), giveCreationsRequestDto.amount());
    }

    @PostMapping("/{userId}/password-reset-code")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary =
                    "A one-time code for a player who forgot their password; replaces an earlier code. Not for admins: 409")
    public PasswordResetCodeDto createPasswordResetCode(@PathVariable long userId) {
        PasswordResetCode passwordResetCode = authenticationService.createPasswordResetCode(userId);
        return PasswordResetCodeDtoBuilder.builder()
                .code(passwordResetCode.code())
                .expiresAt(passwordResetCode.expiresAt())
                .build();
    }
}
