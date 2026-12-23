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
        requireBetweenOneAnd(PULL_PRICE_MAX, gachaSettings.pullPrice(), "The price of a pull");
        requireBetweenOneAnd(
                MAX_WAITING_CREATIONS_MAX, gachaSettings.maxWaitingCreations(), "The limit on waiting creations");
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

    private static void requireBetweenOneAnd(int maximum, int value, String what) {
        if (value < 1 || value > maximum) {
            throw new InvalidGachaSettingsException(String.format("%s must be between 1 and %d", what, maximum));
        }
    }
}
