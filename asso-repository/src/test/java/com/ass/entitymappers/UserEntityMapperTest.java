package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.user.Role;
import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import com.ass.entities.UserEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UserEntityMapperTest {

    @InjectMocks
    private UserEntityMapper userEntityMapper;

    @Test
    void toDomainCopiesEveryUserField() {
        UserEntity userEntity = UserEntity.builder()
                .username("player1")
                .passwordHash("hashed")
                .role(Role.ADMIN)
                .gachaOptIn(true)
                .achievementsOptIn(false)
                .build();
        userEntity.setId(5L);

        assertThat(userEntityMapper.toDomain(userEntity))
                .usingRecursiveComparison()
                .isEqualTo(UserBuilder.builder()
                        .id(5L)
                        .username("player1")
                        .role(Role.ADMIN)
                        .gachaOptIn(true)
                        .achievementsOptIn(false)
                        .build());
    }

    @Test
    void toEntityCopiesEveryFieldAndTheSeparatePasswordHash() {
        User user = UserBuilder.builder()
                .username("player1")
                .role(Role.PLAYER)
                .gachaOptIn(false)
                .achievementsOptIn(true)
                .build();
        UserEntity expected = UserEntity.builder()
                .username("player1")
                .passwordHash("hashed")
                .role(Role.PLAYER)
                .gachaOptIn(false)
                .achievementsOptIn(true)
                .build();

        assertThat(userEntityMapper.toEntity(user, "hashed"))
                .usingRecursiveComparison()
                .isEqualTo(expected);
    }
}
