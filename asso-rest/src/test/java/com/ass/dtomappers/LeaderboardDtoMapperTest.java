package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementLevelProgressBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.achievement.LeaderboardEntryBuilder;
import com.ass.domain.achievement.PlayerProfileBuilder;
import com.ass.domain.achievement.UnlockedAchievementBuilder;
import com.ass.dto.AchievementLevelProgressDtoBuilder;
import com.ass.dto.LeaderboardEntryDtoBuilder;
import com.ass.dto.PlayerProfileDtoBuilder;
import com.ass.dto.UnlockedAchievementDtoBuilder;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaderboardDtoMapperTest {

    private static final Instant UNLOCKED_AT = Instant.parse("2026-12-23T20:00:00Z");

    @InjectMocks
    private LeaderboardDtoMapper leaderboardDtoMapper;

    @Test
    void anEntryKeepsEveryField() {
        assertThat(leaderboardDtoMapper.toDto(LeaderboardEntryBuilder.builder()
                        .rank(1)
                        .userId(5)
                        .username("alice")
                        .permanentAchievements(3)
                        .timesPrestiged(2)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(LeaderboardEntryDtoBuilder.builder()
                        .rank(1)
                        .userId(5)
                        .username("alice")
                        .permanentAchievements(3)
                        .timesPrestiged(2)
                        .build());
    }

    @Test
    void aProfileKeepsEveryField() {
        assertThat(leaderboardDtoMapper.toDto(PlayerProfileBuilder.builder()
                        .userId(5)
                        .username("alice")
                        .permanentAchievements(3)
                        .timesPrestiged(2)
                        .achievements(List.of(UnlockedAchievementBuilder.builder()
                                .ruleId(4)
                                .name("Regular")
                                .statistic(AchievementStatistic.CYCLES)
                                .scope(AchievementScope.ANY_ACTIVITY)
                                .activityId(7L)
                                .activityName("maimai")
                                .resetsAfterPrestige(true)
                                .secret(true)
                                .levels(List.of(AchievementLevelProgressBuilder.builder()
                                        .threshold(1)
                                        .reward(100)
                                        .unlockedAt(UNLOCKED_AT)
                                        .build()))
                                .build()))
                        .hiddenSecrets(1)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(PlayerProfileDtoBuilder.builder()
                        .userId(5)
                        .username("alice")
                        .permanentAchievements(3)
                        .timesPrestiged(2)
                        .achievements(List.of(UnlockedAchievementDtoBuilder.builder()
                                .ruleId(4)
                                .name("Regular")
                                .statistic(AchievementStatistic.CYCLES)
                                .scope(AchievementScope.ANY_ACTIVITY)
                                .activityId(7L)
                                .activityName("maimai")
                                .resetsAfterPrestige(true)
                                .secret(true)
                                .levels(List.of(AchievementLevelProgressDtoBuilder.builder()
                                        .threshold(1)
                                        .reward(100)
                                        .unlockedAt(UNLOCKED_AT)
                                        .build()))
                                .build()))
                        .hiddenSecrets(1)
                        .build());
    }
}
