package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.gacha.GachaSettingsBuilder;
import com.ass.domain.gacha.PlayerGacha;
import com.ass.domain.gacha.PlayerGachaBuilder;
import com.ass.domain.gacha.PullBuilder;
import com.ass.domain.gacha.PullKind;
import com.ass.domain.gacha.PullOutcomeBuilder;
import com.ass.domain.gacha.RarityBuilder;
import com.ass.domain.gacha.RarityEffect;
import com.ass.domain.gacha.RarityProgressBuilder;
import com.ass.dto.PlayerGachaDto;
import com.ass.dto.PlayerGachaDtoBuilder;
import com.ass.dto.PullDtoBuilder;
import com.ass.dto.PullOutcomeDtoBuilder;
import com.ass.dto.PulledItemDtoBuilder;
import com.ass.dto.RarityProgressDtoBuilder;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PullOutcomeDtoMapperTest {

    private static final GachaItem KIRBY = GachaItemBuilder.builder()
            .id(7L)
            .name("Kirby")
            .description("Pink")
            .rarityId(3)
            .imageId(12L)
            .authorName("alice")
            .build();

    private static final PlayerGacha GACHA = PlayerGachaBuilder.builder()
            .balance(new BigDecimal("640.40"))
            .bonusPercent(1)
            .nextBonusPercent(2)
            .gachaSettings(GachaSettingsBuilder.builder()
                    .pullPrice(100)
                    .maxWaitingCreations(10)
                    .build())
            .rarities(List.of(RarityProgressBuilder.builder()
                    .rarity(RarityBuilder.builder()
                            .id(3L)
                            .name("Rare")
                            .color("#3b82f6")
                            .effect(RarityEffect.SHINE)
                            .pullChance(1500)
                            .maxCreationChance(2000)
                            .duplicateCoins(40)
                            .build())
                    .items(74)
                    .owned(12)
                    .waitingCreations(2)
                    .build()))
            .build();

    private static final PlayerGachaDto GACHA_DTO = PlayerGachaDtoBuilder.builder()
            .balance(new BigDecimal("640.40"))
            .bonusPercent(1)
            .nextBonusPercent(2)
            .pullPrice(100)
            .maxWaitingCreations(10)
            .rarities(List.of(RarityProgressDtoBuilder.builder()
                    .id(3)
                    .name("Rare")
                    .color("#3b82f6")
                    .effect(RarityEffect.SHINE)
                    .pullChance(1500)
                    .items(74)
                    .owned(12)
                    .waitingCreations(2)
                    .build()))
            .build();

    @Spy
    private PlayerGachaDtoMapper playerGachaDtoMapper;

    @InjectMocks
    private PullOutcomeDtoMapper pullOutcomeDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(pullOutcomeDtoMapper.toDto(PullOutcomeBuilder.builder()
                        .pulls(List.of(
                                PullBuilder.builder()
                                        .kind(PullKind.DUPLICATE)
                                        .rarityId(3)
                                        .item(KIRBY)
                                        .coins(new BigDecimal("40.40"))
                                        .build(),
                                PullBuilder.builder()
                                        .kind(PullKind.CREATION)
                                        .rarityId(3)
                                        .build()))
                        .playerGacha(GACHA)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(PullOutcomeDtoBuilder.builder()
                        .pulls(List.of(
                                PullDtoBuilder.builder()
                                        .kind(PullKind.DUPLICATE)
                                        .rarityId(3)
                                        .item(PulledItemDtoBuilder.builder()
                                                .id(7)
                                                .name("Kirby")
                                                .description("Pink")
                                                .imageUrl("/api/gacha/items/7/image?version=12")
                                                .author("alice")
                                                .build())
                                        .coins(new BigDecimal("40.40"))
                                        .build(),
                                PullDtoBuilder.builder()
                                        .kind(PullKind.CREATION)
                                        .rarityId(3)
                                        .build()))
                        .gacha(GACHA_DTO)
                        .build());
    }
}
