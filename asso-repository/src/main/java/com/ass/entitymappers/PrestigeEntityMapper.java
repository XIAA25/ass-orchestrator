package com.ass.entitymappers;

import com.ass.domain.achievement.Prestige;
import com.ass.domain.achievement.PrestigeBuilder;
import com.ass.entities.PrestigeEntity;
import org.springframework.stereotype.Component;

@Component
public class PrestigeEntityMapper {

    public PrestigeEntity toEntity(Prestige prestige) {
        return PrestigeEntity.builder()
                .userId(prestige.userId())
                .reward(prestige.reward())
                .prestigedAt(prestige.prestigedAt())
                .build();
    }

    public Prestige toDomain(PrestigeEntity prestigeEntity) {
        return PrestigeBuilder.builder()
                .userId(prestigeEntity.getUserId())
                .reward(prestigeEntity.getReward())
                .prestigedAt(prestigeEntity.getPrestigedAt())
                .build();
    }
}
