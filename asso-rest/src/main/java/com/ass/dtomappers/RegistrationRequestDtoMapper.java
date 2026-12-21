package com.ass.dtomappers;

import com.ass.domain.user.UserRegistration;
import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.dto.RegistrationRequestDto;
import org.springframework.stereotype.Component;

// Request-only DTO: maps inbound only.
@Component
public class RegistrationRequestDtoMapper {

    public UserRegistration toDomain(RegistrationRequestDto registrationRequestDto) {
        return UserRegistrationBuilder.builder()
                .username(registrationRequestDto.username())
                .password(registrationRequestDto.password())
                .gachaOptIn(registrationRequestDto.gachaOptIn())
                .achievementsOptIn(registrationRequestDto.achievementsOptIn())
                .build();
    }
}
