package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementLevelProgressBuilder;
import com.ass.domain.achievement.AchievementProgressBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.achievement.PlayerAchievementsBuilder;
import com.ass.domain.achievement.PrestigeProgressBuilder;
import com.ass.dto.AchievementLevelProgressDtoBuilder;
import com.ass.dto.AchievementProgressDtoBuilder;
import com.ass.dto.PlayerAchievementsDtoBuilder;
import com.ass.dto.PrestigeProgressDtoBuilder;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlayerAchievementsDtoMapperTest {

    private static final Instant UNLOCKED_AT = Instant.parse("2026-12-22T20:00:00Z");

    @InjectMocks
    private PlayerAchievementsDtoMapper playerAchievementsDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(playerAchievementsDtoMapper.toDto(PlayerAchievementsBuilder.builder()
                        .balance(new BigDecimal("250.05"))
                        .prestige(PrestigeProgressBuilder.builder()
                                .timesPrestiged(2)
                                .unlocksThisRun(5)
                                .threshold(8)
                                .reward(500)
                                .build())
                        .achievements(List.of(AchievementProgressBuilder.builder()
                                .ruleId(4)
                                .name("Regular")
                                .statistic(AchievementStatistic.CYCLES)
                                .scope(AchievementScope.ANY_ACTIVITY)
                                .activityId(7L)
                                .activityName("maimai")
                                .resetsAfterPrestige(true)
                                .secret(true)
                                .value(2)
                                .levels(List.of(AchievementLevelProgressBuilder.builder()
                                        .threshold(1)
                                        .reward(100)
                                        .unlockedAt(UNLOCKED_AT)
                                        .build()))
                                .build()))
                        .secretsLeft(3)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(PlayerAchievementsDtoBuilder.builder()
                        .balance(new BigDecimal("250.05"))
                        .prestige(PrestigeProgressDtoBuilder.builder()
                                .timesPrestiged(2)
                                .unlocksThisRun(5)
                                .threshold(8)
                                .reward(500)
                                .build())
                        .achievements(List.of(AchievementProgressDtoBuilder.builder()
                                .ruleId(4)
                                .name("Regular")
                                .statistic(AchievementStatistic.CYCLES)
                                .scope(AchievementScope.ANY_ACTIVITY)
                                .activityId(7L)
                                .activityName("maimai")
                                .resetsAfterPrestige(true)
                                .secret(true)
                                .value(2)
                                .levels(List.of(AchievementLevelProgressDtoBuilder.builder()
                                        .threshold(1)
                                        .reward(100)
                                        .unlockedAt(UNLOCKED_AT)
                                        .build()))
                                .build()))
                        .secretsLeft(3)
                        .build());
    }
}
