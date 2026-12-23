package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.AchievementUnlockBuilder;
import com.ass.entities.AchievementUnlockEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AchievementUnlockEntityMapperTest {

    private static final Instant UNLOCKED_AT = Instant.parse("2026-12-22T20:00:00Z");
    private static final AchievementUnlock UNLOCK = AchievementUnlockBuilder.builder()
            .userId(5)
            .levelId(11L)
            .activityId(7L)
            .run(2)
            .reward(100)
            .unlockedAt(UNLOCKED_AT)
            .build();
    private static final AchievementUnlockEntity ENTITY = AchievementUnlockEntity.builder()
            .userId(5)
            .levelId(11L)
            .activityId(7L)
            .run(2)
            .reward(100)
            .unlockedAt(UNLOCKED_AT)
            .build();

    @InjectMocks
    private AchievementUnlockEntityMapper achievementUnlockEntityMapper;

    @Test
    void toEntityCopiesEveryField() {
        assertThat(achievementUnlockEntityMapper.toEntity(UNLOCK))
                .usingRecursiveComparison()
                .isEqualTo(ENTITY);
    }

    @Test
    void toDomainCopiesEveryFieldAndTheId() {
        AchievementUnlockEntity stored = achievementUnlockEntityMapper.toEntity(UNLOCK);
        stored.setId(9L);

        assertThat(achievementUnlockEntityMapper.toDomain(stored))
                .isEqualTo(AchievementUnlockBuilder.builder(UNLOCK).id(9L).build());
    }
}
