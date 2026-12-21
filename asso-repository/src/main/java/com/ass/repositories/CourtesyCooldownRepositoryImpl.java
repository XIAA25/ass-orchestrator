package com.ass.repositories;

import com.ass.entities.CourtesyCooldownEntity;
import com.ass.genericrepositories.CourtesyCooldownCoreRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class CourtesyCooldownRepositoryImpl implements CourtesyCooldownCoreRepository {

    @Autowired
    private CourtesyCooldownRepository courtesyCooldownRepository;

    @Override
    public Optional<Instant> findExpiry(long userId, long activityId) {
        return courtesyCooldownRepository
                .findByUserIdAndActivityId(userId, activityId)
                .map(CourtesyCooldownEntity::getExpiresAt);
    }

    @Override
    public void save(long userId, long activityId, Instant expiresAt) {
        // Reuses the player's row for this activity, if any: one cooldown per player and activity.
        CourtesyCooldownEntity cooldown = courtesyCooldownRepository
                .findByUserIdAndActivityId(userId, activityId)
                .orElseGet(() -> CourtesyCooldownEntity.builder()
                        .userId(userId)
                        .activityId(activityId)
                        .build());
        cooldown.setExpiresAt(expiresAt);
        courtesyCooldownRepository.save(cooldown);
    }

    @Override
    public void shiftAll(Duration duration) {
        courtesyCooldownRepository.shiftAllBySeconds(duration.toNanos() / 1e9);
    }

    @Override
    public void deleteAll() {
        courtesyCooldownRepository.deleteAllInBatch();
    }
}
