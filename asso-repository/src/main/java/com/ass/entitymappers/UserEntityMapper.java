package com.ass.entitymappers;

import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import com.ass.entities.UserEntity;
import org.springframework.stereotype.Component;

@Component
public class UserEntityMapper {

    public User toDomain(UserEntity userEntity) {
        return UserBuilder.builder()
                .id(userEntity.getId())
                .username(userEntity.getUsername())
                .role(userEntity.getRole())
                .metaGameOptIn(userEntity.isMetaGameOptIn())
                .bannedAt(userEntity.getBannedAt())
                .lastSeenAt(userEntity.getLastSeenAt())
                .build();
    }

    // The password hash is not part of the domain User, so it is passed separately.
    public UserEntity toEntity(User user, String passwordHash) {
        UserEntity userEntity = UserEntity.builder()
                .username(user.username())
                .passwordHash(passwordHash)
                .role(user.role())
                .metaGameOptIn(user.metaGameOptIn())
                .bannedAt(user.bannedAt())
                .lastSeenAt(user.lastSeenAt())
                .build();
        userEntity.setId(user.id());
        return userEntity;
    }
}
