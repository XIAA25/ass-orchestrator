package com.ass.gacha;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.Pull;
import com.ass.domain.gacha.PullBuilder;
import com.ass.domain.gacha.PullKind;
import com.ass.domain.gacha.Rarity;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;

/**
 * Rolls one player's pulls, one after the other (gacha spec, G-D2 and G-D3): an item found by one pull counts as found for
 * the next. It only decides; {@link PullService} pays and stores.
 */
class GachaMachine {

    private final List<Rarity> rarities;
    private final Map<Long, List<GachaItem>> itemsByRarityId;
    private final Set<Long> discoveredItemIds;
    private final Set<Long> ownedItemIds;
    private final int bonusPercent;
    private final RandomGenerator randomGenerator;

    /**
     * @param rarities their pull chances add up to 100%
     * @param discoveredItemIds the items at least one player has
     * @param ownedItemIds the items the player who pulls has
     * @param bonusPercent how many percent more a duplicate pays them
     */
    GachaMachine(
            List<Rarity> rarities,
            List<GachaItem> items,
            Set<Long> discoveredItemIds,
            Set<Long> ownedItemIds,
            int bonusPercent,
            RandomGenerator randomGenerator) {
        this.rarities = rarities;
        this.itemsByRarityId = items.stream().collect(Collectors.groupingBy(GachaItem::rarityId));
        // Copies: every new item is added.
        this.discoveredItemIds = new HashSet<>(discoveredItemIds);
        this.ownedItemIds = new HashSet<>(ownedItemIds);
        this.bonusPercent = bonusPercent;
        this.randomGenerator = randomGenerator;
    }

    Pull pull() {
        Rarity rarity = rollRarity();
        List<GachaItem> items = itemsByRarityId.getOrDefault(rarity.id(), List.of());
        PullBuilder pull = PullBuilder.builder().rarityId(rarity.id()).coins(BigDecimal.ZERO);
        if (items.isEmpty() || rollCreation(rarity, items)) {
            return pull.kind(PullKind.CREATION).build();
        }
        GachaItem item = items.get(randomGenerator.nextInt(items.size()));
        pull.item(item);
        if (!ownedItemIds.add(item.id())) {
            return pull.kind(PullKind.DUPLICATE).coins(duplicateCoins(rarity)).build();
        }
        discoveredItemIds.add(item.id());
        return pull.kind(PullKind.NEW_ITEM).build();
    }

    /** Whole coins times a whole percentage is a whole number of hundredths, so nothing is rounded. */
    private BigDecimal duplicateCoins(Rarity rarity) {
        return BigDecimal.valueOf(rarity.duplicateCoins() * (100L + bonusPercent), 2);
    }

    private Rarity rollRarity() {
        int roll = randomGenerator.nextInt(RarityService.ALWAYS);
        for (Rarity rarity : rarities) {
            roll -= rarity.pullChance();
            if (roll < 0) {
                return rarity;
            }
        }
        throw new IllegalStateException("The pull chances do not add up to 100%");
    }

    /** The chance is the rarity's maximum × discovered ÷ existing, in whole numbers so nothing is rounded. */
    private boolean rollCreation(Rarity rarity, List<GachaItem> items) {
        long discovered = items.stream()
                .filter(item -> discoveredItemIds.contains(item.id()))
                .count();
        return randomGenerator.nextLong((long) RarityService.ALWAYS * items.size())
                < rarity.maxCreationChance() * discovered;
    }
}
