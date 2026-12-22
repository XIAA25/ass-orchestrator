package com.ass.controllers;

import com.ass.domain.authentication.AuthenticationResult;
import com.ass.dto.LoginRequestDto;
import com.ass.dto.RegistrationRequestDto;
import com.ass.dto.ResetPasswordRequestDto;
import com.ass.dto.UserDto;
import com.ass.dtomappers.RegistrationRequestDtoMapper;
import com.ass.dtomappers.UserDtoMapper;
import com.ass.exceptions.InvalidTokenException;
import com.ass.genericrepositories.AuthenticationCookieManager;
import com.ass.services.AuthenticationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/authentication")
@Tag(name = "Authentication", description = "Registration and login. Credentials travel in HttpOnly cookies.")
public class AuthenticationController {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private AuthenticationCookieManager authenticationCookieManager;

    @Autowired
    private RegistrationRequestDtoMapper registrationRequestDtoMapper;

    @Autowired
    private UserDtoMapper userDtoMapper;

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("permitAll()")
    @Operation(summary = "Register a player and log them in")
    public UserDto register(
            @Valid @RequestBody RegistrationRequestDto registrationRequestDto, HttpServletResponse response) {
        AuthenticationResult authenticationResult =
                authenticationService.register(registrationRequestDtoMapper.toDomain(registrationRequestDto));
        return authenticated(authenticationResult, response);
    }

    @PostMapping("/login")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Log in with a username and password")
    public UserDto login(@Valid @RequestBody LoginRequestDto loginRequestDto, HttpServletResponse response) {
        AuthenticationResult authenticationResult =
                authenticationService.login(loginRequestDto.username(), loginRequestDto.password());
        return authenticated(authenticationResult, response);
    }

    @PostMapping("/refresh")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Exchange the refresh-token cookie for a new pair of tokens")
    public UserDto refresh(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken =
                authenticationCookieManager.readRefreshToken(request).orElseThrow(InvalidTokenException::new);
        return authenticated(authenticationService.refresh(refreshToken), response);
    }

    @PostMapping("/reset-password")
    @PreAuthorize("permitAll()")
    @Operation(summary = "Set a new password with a code from the admin, and log in")
    public UserDto resetPassword(
            @Valid @RequestBody ResetPasswordRequestDto resetPasswordRequestDto, HttpServletResponse response) {
        AuthenticationResult authenticationResult = authenticationService.resetPassword(
                resetPasswordRequestDto.username(),
                resetPasswordRequestDto.code(),
                resetPasswordRequestDto.newPassword());
        return authenticated(authenticationResult, response);
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("permitAll()")
    @Operation(summary = "Log out on this device by clearing the authentication cookies")
    public void logout(HttpServletResponse response) {
        authenticationCookieManager.clearAuthenticationCookies(response);
    }

    private UserDto authenticated(AuthenticationResult authenticationResult, HttpServletResponse response) {
        authenticationCookieManager.writeAuthenticationCookies(authenticationResult.tokens(), response);
        return userDtoMapper.toDto(authenticationResult.user());
    }
}
