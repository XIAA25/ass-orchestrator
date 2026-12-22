package com.ass.repositories;

import com.ass.domain.user.User;
import com.ass.entities.UserEntity;
import com.ass.entitymappers.UserEntityMapper;
import com.ass.exceptions.UserNotFoundException;
import com.ass.exceptions.UsernameAlreadyTakenException;
import com.ass.genericrepositories.UserCoreRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class UserRepositoryImpl implements UserCoreRepository {

    static final String USERNAME_UNIQUE_INDEX = "ux_app_user_username_lower";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserEntityMapper userEntityMapper;

    @Override
    public Optional<User> findById(long id) {
        return userRepository.findById(id).map(userEntityMapper::toDomain);
    }

    @Override
    public List<User> findAllByIds(Collection<Long> ids) {
        return userRepository.findAllById(ids).stream()
                .map(userEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<User> findAll() {
        return userRepository.findAllOrderByUsername().stream()
                .map(userEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<User> findByUsernameIgnoreCase(String username) {
        return userRepository.findByUsernameIgnoreCase(username).map(userEntityMapper::toDomain);
    }

    @Override
    public Optional<String> findPasswordHashById(long id) {
        return userRepository.findPasswordHashById(id);
    }

    @Override
    public void updatePasswordHash(long id, String passwordHash) {
        UserEntity userEntity = existing(id);
        userEntity.setPasswordHash(passwordHash);
        userEntity.setPasswordResetCodeHash(null);
        userEntity.setPasswordResetCodeExpiresAt(null);
        userRepository.save(userEntity);
    }

    @Override
    public Optional<String> findPasswordResetCodeHashForUpdate(long id, Instant now) {
        return userRepository.findPasswordResetCodeHashForUpdate(id, now);
    }

    @Override
    public void updatePasswordResetCode(long id, String codeHash, Instant expiresAt) {
        UserEntity userEntity = existing(id);
        userEntity.setPasswordResetCodeHash(codeHash);
        userEntity.setPasswordResetCodeExpiresAt(expiresAt);
        userRepository.save(userEntity);
    }

    @Override
    public Optional<String> findDiscordUserIdById(long id) {
        return userRepository.findDiscordUserIdById(id);
    }

    @Override
    public void updateDiscordUserId(long id, String discordUserId) {
        UserEntity userEntity = existing(id);
        userEntity.setDiscordUserId(discordUserId);
        userRepository.save(userEntity);
    }

    @Override
    public void updateMetaGameOptIn(long id, boolean metaGameOptIn) {
        UserEntity userEntity = existing(id);
        userEntity.setMetaGameOptIn(metaGameOptIn);
        userRepository.save(userEntity);
    }

    @Override
    public List<String> findDiscordUserIdsByIds(Collection<Long> ids) {
        return userRepository.findDiscordUserIdsByIds(ids);
    }

    @Override
    public List<String> findDiscordUserIdsSeenSince(Instant since) {
        return userRepository.findDiscordUserIdsSeenSince(since);
    }

    @Override
    public void updateLastSeenAt(long id, Instant lastSeenAt) {
        userRepository.updateLastSeenAt(id, lastSeenAt);
    }

    @Override
    public void updateBannedAt(long id, Instant bannedAt) {
        UserEntity userEntity = existing(id);
        userEntity.setBannedAt(bannedAt);
        userRepository.save(userEntity);
    }

    @Override
    public User create(User user, String passwordHash) {
        try {
            // Flush now so a unique-index violation surfaces here, where it can be translated.
            return userEntityMapper.toDomain(
                    userRepository.saveAndFlush(userEntityMapper.toEntity(user, passwordHash)));
        } catch (DataIntegrityViolationException e) {
            if (e.getCause() instanceof ConstraintViolationException constraintViolation
                    && USERNAME_UNIQUE_INDEX.equalsIgnoreCase(constraintViolation.getConstraintName())) {
                throw new UsernameAlreadyTakenException(user.username());
            }
            throw e;
        }
    }

    private UserEntity existing(long id) {
        return userRepository.findById(id).orElseThrow(() -> new UserNotFoundException(id));
    }
}
