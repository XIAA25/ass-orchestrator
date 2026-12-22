package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.AchievementPreviewBuilder;
import com.ass.dto.AchievementPreviewDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AchievementPreviewDtoMapperTest {

    @InjectMocks
    private AchievementPreviewDtoMapper achievementPreviewDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(achievementPreviewDtoMapper.toDto(AchievementPreviewBuilder.builder()
                        .achievements(12)
                        .players(5)
                        .reward(1900)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(AchievementPreviewDtoBuilder.builder()
                        .achievements(12)
                        .players(5)
                        .reward(1900)
                        .build());
    }
}
