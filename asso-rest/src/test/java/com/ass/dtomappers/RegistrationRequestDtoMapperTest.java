package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.user.UserRegistrationBuilder;
import com.ass.dto.RegistrationRequestDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RegistrationRequestDtoMapperTest {

    @InjectMocks
    private RegistrationRequestDtoMapper registrationRequestDtoMapper;

    @Test
    void toDomainCopiesEveryField() {
        assertThat(registrationRequestDtoMapper.toDomain(RegistrationRequestDtoBuilder.builder()
                        .username("player1")
                        .password("correct-horse")
                        .gachaOptIn(false)
                        .achievementsOptIn(true)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(UserRegistrationBuilder.builder()
                        .username("player1")
                        .password("correct-horse")
                        .gachaOptIn(false)
                        .achievementsOptIn(true)
                        .build());
    }
}
