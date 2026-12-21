package com.ass.dtomappers;

import com.ass.domain.user.User;
import com.ass.dto.UserDto;
import com.ass.dto.UserDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class UserDtoMapper {

    public UserDto toDto(User user) {
        return UserDtoBuilder.builder()
                .id(user.id())
                .username(user.username())
                .role(user.role().name())
                .gachaOptIn(user.gachaOptIn())
                .achievementsOptIn(user.achievementsOptIn())
                .build();
    }
}
