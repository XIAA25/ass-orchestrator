package com.ass.dtomappers;

import com.ass.domain.achievement.UnseenUnlock;
import com.ass.dto.UnseenUnlockDto;
import com.ass.dto.UnseenUnlockDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class UnseenUnlockDtoMapper {

    public UnseenUnlockDto toDto(UnseenUnlock unseenUnlock) {
        return UnseenUnlockDtoBuilder.builder()
                .unlockId(unseenUnlock.unlockId())
                .name(unseenUnlock.name())
                .statistic(unseenUnlock.statistic())
                .scope(unseenUnlock.scope())
                .activityName(unseenUnlock.activityName())
                .threshold(unseenUnlock.threshold())
                .reward(unseenUnlock.reward())
                .build();
    }
}
