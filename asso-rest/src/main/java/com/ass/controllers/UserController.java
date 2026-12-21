package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.UserDto;
import com.ass.dtomappers.UserDtoMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private UserDtoMapper userDtoMapper;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "The logged-in user")
    public UserDto getCurrentUser() {
        return userDtoMapper.toDto(currentUserContextHolder.getCurrentUser());
    }
}
