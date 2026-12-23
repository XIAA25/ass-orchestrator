package com.ass.gacha;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.gacha.Pull;
import com.ass.domain.gacha.PullKind;
import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityBuilder;
import java.math.BigDecimal;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class GachaMachineTest {

    private static final int PULLS = 100_000;
    private static final GachaItem KIRBY = item(1, 1);
    private static final GachaItem YOSHI = item(2, 1);

    // A fixed seed: the same rolls in every run.
    private final Random random = new Random(42);

    @Test
    void anEmptyRarityAlwaysGivesACreation() {
        GachaMachine gachaMachine = machine(List.of(rarity(1, 10_000, 0)), List.of(), Set.of(), Set.of());

        assertThat(pulls(gachaMachine, 100)).allSatisfy(pull -> {
            assertThat(pull.kind()).isEqualTo(PullKind.CREATION);
            assertThat(pull.item()).isNull();
            assertThat(pull.rarityId()).isEqualTo(1);
        });
    }

    @Test
    void anItemIsNewOnceAndSoldAfterThat() {
        GachaMachine gachaMachine = machine(List.of(rarity(1, 10_000, 0)), List.of(KIRBY), Set.of(), Set.of());

        assertThat(gachaMachine.pull().kind()).isEqualTo(PullKind.NEW_ITEM);
        assertThat(pulls(gachaMachine, 5)).allSatisfy(pull -> {
            assertThat(pull.kind()).isEqualTo(PullKind.DUPLICATE);
            assertThat(pull.item()).isEqualTo(KIRBY);
            assertThat(pull.coins()).isEqualByComparingTo("5");
        });
    }

    @ParameterizedTest
    @CsvSource({"0, 5.00", "1, 5.05", "10, 5.50", "200, 15.00"})
    void theBonusIsExactToTheHundredth(int bonusPercent, String coins) {
        GachaMachine gachaMachine = new GachaMachine(
                List.of(rarity(1, 10_000, 0)), List.of(KIRBY), Set.of(1L), Set.of(1L), bonusPercent, random);

        assertThat(gachaMachine.pull().coins()).isEqualTo(new BigDecimal(coins));
    }

    @Test
    void anItemThePlayerAlreadyHadIsSold() {
        GachaMachine gachaMachine = machine(List.of(rarity(1, 10_000, 0)), List.of(KIRBY), Set.of(1L), Set.of(1L));

        assertThat(gachaMachine.pull().kind()).isEqualTo(PullKind.DUPLICATE);
    }

    @Test
    void theRaritiesFollowTheirPullChances() {
        List<Rarity> rarities = List.of(rarity(1, 7000, 0), rarity(2, 2990, 0), rarity(3, 10, 0), rarity(4, 0, 0));
        List<Pull> pulls = pulls(machine(rarities, List.of(), Set.of(), Set.of()), PULLS);

        assertThat(shareOfRarity(1, pulls)).isCloseTo(0.7, within(0.01));
        assertThat(shareOfRarity(2, pulls)).isCloseTo(0.299, within(0.01));
        assertThat(shareOfRarity(3, pulls)).isCloseTo(0.001, within(0.0005));
        assertThat(shareOfRarity(4, pulls)).isZero();
    }

    @Test
    void theCreationChanceGrowsWithTheItemsAnyoneHas() {
        List<Rarity> rarities = List.of(rarity(1, 10_000, 4000));
        List<GachaItem> items = List.of(KIRBY, YOSHI);

        // Nobody has anything: the first pull can't be a creation.
        for (int index = 0; index < 1000; index++) {
            assertThat(machine(rarities, items, Set.of(), Set.of()).pull().kind())
                    .isEqualTo(PullKind.NEW_ITEM);
        }
        assertThat(shareOfCreations(rarities, items, Set.of(1L))).isCloseTo(0.2, within(0.01));
        assertThat(shareOfCreations(rarities, items, Set.of(1L, 2L))).isCloseTo(0.4, within(0.01));
    }

    private double shareOfCreations(List<Rarity> rarities, List<GachaItem> items, Set<Long> discoveredItemIds) {
        long creations = Stream.generate(() ->
                        machine(rarities, items, discoveredItemIds, Set.of()).pull())
                .limit(PULLS)
                .filter(pull -> pull.kind() == PullKind.CREATION)
                .count();
        return (double) creations / PULLS;
    }

    private static double shareOfRarity(long rarityId, List<Pull> pulls) {
        return (double) pulls.stream()
                        .filter(pull -> pull.rarityId() == rarityId)
                        .count()
                / pulls.size();
    }

    private static List<Pull> pulls(GachaMachine gachaMachine, int count) {
        return Stream.generate(gachaMachine::pull).limit(count).toList();
    }

    private GachaMachine machine(
            List<Rarity> rarities, List<GachaItem> items, Set<Long> discoveredItemIds, Set<Long> ownedItemIds) {
        return new GachaMachine(rarities, items, discoveredItemIds, ownedItemIds, 0, random);
    }

    private static Rarity rarity(long id, int pullChance, int maxCreationChance) {
        return RarityBuilder.builder()
                .id(id)
                .pullChance(pullChance)
                .maxCreationChance(maxCreationChance)
                .duplicateCoins(5)
                .build();
    }

    private static GachaItem item(long id, long rarityId) {
        return GachaItemBuilder.builder().id(id).rarityId(rarityId).build();
    }
}
