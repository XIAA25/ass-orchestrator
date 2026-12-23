package com.ass.gacha;

import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsOverview;
import com.ass.domain.gacha.GachaSettingsOverviewBuilder;
import com.ass.exceptions.InvalidGachaSettingsException;
import com.ass.genericrepositories.GachaSettingsCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.genericrepositories.RarityCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the admin sets about pulling; the rarities have their own form ({@link RarityService}). */
@Service
public class GachaSettingsService {

    static final int PULL_PRICE_MAX = 1_000_000;
    static final int MAX_WAITING_CREATIONS_MAX = 1000;
    static final int PRESTIGE_BONUS_PERCENT_MAX = 100;
    static final int MAX_BONUS_PRESTIGES_MAX = 1000;

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private GachaSettingsCoreRepository gachaSettingsCoreRepository;

    @Autowired
    private RarityCoreRepository rarityCoreRepository;

    @Transactional(readOnly = true)
    public GachaSettingsOverview getSettings() {
        return overview(gachaSettingsCoreRepository.find());
    }

    @Transactional
    public GachaSettingsOverview updateSettings(GachaSettings gachaSettings) {
        metaGameCoreRepository.lockMetaGame();
        requireBetween(1, PULL_PRICE_MAX, gachaSettings.pullPrice(), "The price of a pull");
        requireBetween(
                1, MAX_WAITING_CREATIONS_MAX, gachaSettings.maxWaitingCreations(), "The limit on waiting creations");
        requireBetween(0, PRESTIGE_BONUS_PERCENT_MAX, gachaSettings.prestigeBonusPercent(), "The bonus per prestige");
        requireBetween(
                0, MAX_BONUS_PRESTIGES_MAX, gachaSettings.maxBonusPrestiges(), "The number of prestiges that count");
        return overview(gachaSettingsCoreRepository.save(gachaSettings));
    }

    private GachaSettingsOverview overview(GachaSettings gachaSettings) {
        long returnOfTenThousandPulls = rarityCoreRepository.findAll().stream()
                .mapToLong(rarity -> (long) rarity.pullChance() * rarity.duplicateCoins())
                .sum();
        return GachaSettingsOverviewBuilder.builder()
                .gachaSettings(gachaSettings)
                .averageDuplicateReturn((double) returnOfTenThousandPulls / RarityService.ALWAYS)
                .build();
    }

    private static void requireBetween(int minimum, int maximum, int value, String what) {
        if (value < minimum || value > maximum) {
            throw new InvalidGachaSettingsException(
                    String.format("%s must be between %d and %d", what, minimum, maximum));
        }
    }
}
