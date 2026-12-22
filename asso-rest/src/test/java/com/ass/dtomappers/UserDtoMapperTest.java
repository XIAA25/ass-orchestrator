package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.user.Role;
import com.ass.domain.user.UserBuilder;
import com.ass.dto.UserDtoBuilder;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserDtoMapperTest {

    @InjectMocks
    private UserDtoMapper userDtoMapper;

    @Test
    void toDtoCopiesEveryFieldAndNamesTheRole() {
        assertThat(userDtoMapper.toDto(UserBuilder.builder()
                        .id(3L)
                        .username("player1")
                        .role(Role.PLAYER)
                        .metaGameOptIn(true)
                        .bannedAt(Instant.parse("2026-12-22T20:00:00Z"))
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(UserDtoBuilder.builder()
                        .id(3L)
                        .username("player1")
                        .role("PLAYER")
                        .metaGameOptIn(true)
                        .bannedAt(Instant.parse("2026-12-22T20:00:00Z"))
                        .build());
    }
}
