package com.ass.gacha;

import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityBuilder;
import com.ass.domain.gacha.RarityOverview;
import com.ass.domain.gacha.RarityOverviewBuilder;
import com.ass.exceptions.InvalidRarityException;
import com.ass.exceptions.RarityNotEmptyException;
import com.ass.genericrepositories.GachaItemCoreRepository;
import com.ass.genericrepositories.GiftCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.genericrepositories.RarityCoreRepository;
import com.ass.genericrepositories.WaitingCreationCoreRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The rarities, all set by the admin (gacha spec, G-D3). */
@Service
public class RarityService {

    static final int RARITIES_MAX = 20;
    static final int NAME_MAX_LENGTH = 30;
    static final int DUPLICATE_COINS_MAX = 1_000_000;
    /** 100%, in hundredths of a percent. */
    static final int ALWAYS = 10_000;

    private static final Pattern COLOR_PATTERN = Pattern.compile("#[0-9a-fA-F]{6}");

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private RarityCoreRepository rarityCoreRepository;

    @Autowired
    private GachaItemCoreRepository gachaItemCoreRepository;

    @Autowired
    private WaitingCreationCoreRepository waitingCreationCoreRepository;

    @Autowired
    private GiftCoreRepository giftCoreRepository;

    @Transactional(readOnly = true)
    public List<RarityOverview> listRarities() {
        Map<Long, Integer> itemCounts = gachaItemCoreRepository.countByRarityId();
        Map<Long, Integer> waitingCreations = waitingCreationCoreRepository.countAllByRarityId();
        return rarityCoreRepository.findAll().stream()
                .map(rarity -> RarityOverviewBuilder.builder()
                        .rarity(rarity)
                        .items(itemCounts.getOrDefault(rarity.id(), 0))
                        .waitingCreations(waitingCreations.getOrDefault(rarity.id(), 0))
                        .build())
                .toList();
    }

    /**
     * Under the lock, so no item can be added to a rarity while it is removed. The creations waiting for a removed rarity
     * are lost, and so is the notice about creations of it that were given.
     */
    @Transactional
    public List<RarityOverview> updateRarities(List<Rarity> rarities) {
        metaGameCoreRepository.lockMetaGame();
        List<Rarity> valid = validate(rarities);
        Set<Long> keptIds =
                valid.stream().map(Rarity::id).filter(Objects::nonNull).collect(Collectors.toSet());
        List<Long> removedIds = new ArrayList<>();
        for (RarityOverview existing : listRarities()) {
            if (!keptIds.contains(existing.rarity().id())) {
                if (existing.items() > 0) {
                    throw new RarityNotEmptyException(existing.rarity().name(), existing.items());
                }
                removedIds.add(existing.rarity().id());
            }
        }
        waitingCreationCoreRepository.deleteByRarityIds(removedIds);
        giftCoreRepository.deleteByRarityIds(removedIds);
        rarityCoreRepository.replaceAll(valid);
        return listRarities();
    }

    /** Returns them as they are stored: names trimmed, colours in lower case. */
    private static List<Rarity> validate(List<Rarity> rarities) {
        if (rarities.isEmpty() || rarities.size() > RARITIES_MAX) {
            throw new InvalidRarityException(String.format("There must be 1 to %d rarities", RARITIES_MAX));
        }
        Set<String> names = new HashSet<>();
        Set<Long> ids = new HashSet<>();
        int totalPullChance = 0;
        for (Rarity rarity : rarities) {
            String name = rarity.name().trim();
            if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
                throw new InvalidRarityException(
                        String.format("A rarity's name must be 1 to %d characters long", NAME_MAX_LENGTH));
            }
            if (!names.add(name.toLowerCase(Locale.ROOT)) || (rarity.id() != null && !ids.add(rarity.id()))) {
                throw new InvalidRarityException(String.format("%s is there twice", name));
            }
            if (!COLOR_PATTERN.matcher(rarity.color()).matches()) {
                throw new InvalidRarityException("Colours must be written as #rrggbb, for example #f97316");
            }
            requireChance(rarity.pullChance(), name, "pull");
            requireChance(rarity.maxCreationChance(), name, "maximum creation");
            if (rarity.duplicateCoins() < 0 || rarity.duplicateCoins() > DUPLICATE_COINS_MAX) {
                throw new InvalidRarityException(String.format(
                        "What a duplicate pays must be between 0 and %d (%s)", DUPLICATE_COINS_MAX, name));
            }
            totalPullChance += rarity.pullChance();
        }
        if (totalPullChance != ALWAYS) {
            throw new InvalidRarityException("The pull chances must add up to 100%");
        }
        return rarities.stream()
                .map(rarity -> RarityBuilder.builder(rarity)
                        .name(rarity.name().trim())
                        .color(rarity.color().toLowerCase(Locale.ROOT))
                        .build())
                .toList();
    }

    private static void requireChance(int chance, String name, String what) {
        if (chance < 0 || chance > ALWAYS) {
            throw new InvalidRarityException(
                    String.format("The %s chance must be between 0%% and 100%% (%s)", what, name));
        }
    }
}
