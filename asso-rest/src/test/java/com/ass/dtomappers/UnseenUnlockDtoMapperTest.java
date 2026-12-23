package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.achievement.UnseenUnlockBuilder;
import com.ass.dto.UnseenUnlockDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UnseenUnlockDtoMapperTest {

    @InjectMocks
    private UnseenUnlockDtoMapper unseenUnlockDtoMapper;

    @Test
    void itKeepsEveryField() {
        assertThat(unseenUnlockDtoMapper.toDto(UnseenUnlockBuilder.builder()
                        .unlockId(12)
                        .name("Regular")
                        .statistic(AchievementStatistic.CYCLES)
                        .scope(AchievementScope.ANY_ACTIVITY)
                        .activityName("maimai")
                        .threshold(3)
                        .reward(300)
                        .build()))
                .isEqualTo(UnseenUnlockDtoBuilder.builder()
                        .unlockId(12)
                        .name("Regular")
                        .statistic(AchievementStatistic.CYCLES)
                        .scope(AchievementScope.ANY_ACTIVITY)
                        .activityName("maimai")
                        .threshold(3)
                        .reward(300)
                        .build());
    }
}
