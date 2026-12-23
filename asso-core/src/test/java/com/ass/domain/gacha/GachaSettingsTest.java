package com.ass.domain.gacha;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class GachaSettingsTest {

    @Test
    void everyPrestigeAddsToTheBonusUpToTheMaximum() {
        GachaSettings gachaSettings = GachaSettingsBuilder.builder()
                .prestigeBonusPercent(2)
                .maxBonusPrestiges(200)
                .build();

        assertThat(gachaSettings.bonusPercentAfter(0)).isZero();
        assertThat(gachaSettings.bonusPercentAfter(3)).isEqualTo(6);
        assertThat(gachaSettings.bonusPercentAfter(200)).isEqualTo(400);
        assertThat(gachaSettings.bonusPercentAfter(201)).isEqualTo(400);
    }
}
