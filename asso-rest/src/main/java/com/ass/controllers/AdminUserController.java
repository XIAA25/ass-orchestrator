package com.ass.controllers;

import com.ass.domain.authentication.PasswordResetCode;
import com.ass.dto.PasswordResetCodeDto;
import com.ass.dto.PasswordResetCodeDtoBuilder;
import com.ass.dto.UserDto;
import com.ass.dtomappers.UserDtoMapper;
import com.ass.services.AuthenticationService;
import com.ass.services.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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
    private UserDtoMapper userDtoMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Every user, sorted by username, e.g. to pick a player to add to a queue")
    public List<UserDto> listUsers() {
        return userService.listUsers().stream().map(userDtoMapper::toDto).toList();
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
