package com.ass.gacha;

import com.ass.domain.currency.CurrencyTransaction;
import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.OwnedItem;
import com.ass.domain.gacha.PlayerGacha;
import com.ass.domain.gacha.PlayerGachaBuilder;
import com.ass.domain.gacha.Pull;
import com.ass.domain.gacha.PullKind;
import com.ass.domain.gacha.PullOutcome;
import com.ass.domain.gacha.PullOutcomeBuilder;
import com.ass.domain.gacha.RarityProgressBuilder;
import com.ass.domain.image.Image;
import com.ass.domain.user.User;
import com.ass.exceptions.CannotAffordPullsException;
import com.ass.exceptions.GachaItemNotFoundException;
import com.ass.exceptions.InvalidPullException;
import com.ass.exceptions.MetaGameOffException;
import com.ass.exceptions.NoCreationWaitingException;
import com.ass.exceptions.TooManyCreationsWaitingException;
import com.ass.genericrepositories.FreePullCoreRepository;
import com.ass.genericrepositories.GachaItemCoreRepository;
import com.ass.genericrepositories.GachaSettingsCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.genericrepositories.OwnedItemCoreRepository;
import com.ass.genericrepositories.PrestigeCoreRepository;
import com.ass.genericrepositories.RarityCoreRepository;
import com.ass.genericrepositories.WaitingCreationCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A player's gacha: pulling, creating items, and what they have (gacha spec, G-D2 to G-D5 and G-D9). */
@Service
public class PullService {

    static final int PULLS_MAX = 1000;

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private GachaSettingsCoreRepository gachaSettingsCoreRepository;

    @Autowired
    private RarityCoreRepository rarityCoreRepository;

    @Autowired
    private GachaItemCoreRepository gachaItemCoreRepository;

    @Autowired
    private OwnedItemCoreRepository ownedItemCoreRepository;

    @Autowired
    private WaitingCreationCoreRepository waitingCreationCoreRepository;

    @Autowired
    private FreePullCoreRepository freePullCoreRepository;

    @Autowired
    private PrestigeCoreRepository prestigeCoreRepository;

    @Autowired
    private GachaItemService gachaItemService;

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private UserService userService;

    @Autowired
    private RandomGenerator randomGenerator;

    @Autowired
    private Clock clock;

    @Transactional(readOnly = true)
    public PlayerGacha getGacha(long userId) {
        requireParticipant(userId);
        return gachaOf(userId);
    }

    @Transactional(readOnly = true)
    public List<OwnedItem> listOwnedItems(long userId) {
        requireParticipant(userId);
        return ownedItemCoreRepository.findByUserId(userId);
    }

    /** An item the player doesn't have is "not found", like one that doesn't exist: nothing about it may leak. */
    @Transactional(readOnly = true)
    public Image getOwnedItemImage(long userId, long itemId) {
        requireParticipant(userId);
        if (!ownedItemCoreRepository.findItemIdsByUserId(userId).contains(itemId)) {
            throw new GachaItemNotFoundException(itemId);
        }
        return gachaItemService.getItemImage(itemId);
    }

    /** All or nothing, and under the lock: two requests at the same moment can't spend the same coins or free pulls. */
    @Transactional
    public PullOutcome pull(long userId, int count) {
        metaGameCoreRepository.lockMetaGame();
        requireParticipant(userId);
        if (count < 1 || count > PULLS_MAX) {
            throw new InvalidPullException(PULLS_MAX);
        }
        GachaSettings gachaSettings = gachaSettingsCoreRepository.find();
        int waiting = waitingCreationCoreRepository.countByRarityId(userId).values().stream()
                .mapToInt(Integer::intValue)
                .sum();
        if (waiting >= gachaSettings.maxWaitingCreations()) {
            throw new TooManyCreationsWaitingException(waiting, gachaSettings.maxWaitingCreations());
        }
        int freePulls = freePullCoreRepository.count(userId);
        long affordable = freePulls + currencyService.getBalance(userId).longValue() / gachaSettings.pullPrice();
        if (count > affordable) {
            throw new CannotAffordPullsException(affordable);
        }

        GachaMachine gachaMachine = new GachaMachine(
                rarityCoreRepository.findAll(),
                gachaItemCoreRepository.findAll(),
                ownedItemCoreRepository.findDiscoveredItemIds(),
                ownedItemCoreRepository.findItemIdsByUserId(userId),
                gachaSettings.bonusPercentAfter(countPrestiges(userId)),
                randomGenerator);
        List<Pull> pulls = new ArrayList<>();
        for (int index = 0; index < count; index++) {
            pulls.add(gachaMachine.pull());
        }
        int usedFreePulls = Math.min(count, freePulls);
        store(userId, usedFreePulls, (count - usedFreePulls) * gachaSettings.pullPrice(), pulls);
        return PullOutcomeBuilder.builder()
                .pulls(pulls)
                .playerGacha(gachaOf(userId))
                .build();
    }

    /**
     * All in one transaction: without a waiting creation, the item is not stored either. Storing it comes first, because
     * that shrinks the image before it takes the lock.
     */
    @Transactional
    public PlayerGacha useCreation(long userId, GachaItem gachaItem, byte[] image) {
        requireParticipant(userId);
        GachaItem created = gachaItemService.createItem(
                GachaItemBuilder.builder(gachaItem).authorId(userId).build(), image);
        if (!waitingCreationCoreRepository.removeOne(userId, created.rarityId())) {
            throw new NoCreationWaitingException();
        }
        ownedItemCoreRepository.add(userId, List.of(created.id()), clock.instant());
        return gachaOf(userId);
    }

    @Transactional(readOnly = true)
    public boolean isItemNameTaken(long userId, String name) {
        requireParticipant(userId);
        return gachaItemService.isNameTaken(name);
    }

    private void store(long userId, int usedFreePulls, int price, List<Pull> pulls) {
        if (usedFreePulls > 0) {
            freePullCoreRepository.add(userId, -usedFreePulls);
        }
        List<CurrencyTransaction> currencyTransactions = new ArrayList<>();
        if (price > 0) {
            currencyTransactions.add(transaction(userId, BigDecimal.valueOf(-price), CurrencyTransactionReason.PULL));
        }
        BigDecimal duplicateCoins = pulls.stream().map(Pull::coins).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (duplicateCoins.signum() > 0) {
            currencyTransactions.add(transaction(userId, duplicateCoins, CurrencyTransactionReason.DUPLICATE));
        }
        currencyService.pay(currencyTransactions);
        ownedItemCoreRepository.add(
                userId,
                ofKind(PullKind.NEW_ITEM, pulls).stream()
                        .map(pull -> pull.item().id())
                        .toList(),
                clock.instant());
        waitingCreationCoreRepository.add(
                userId,
                ofKind(PullKind.CREATION, pulls).stream().map(Pull::rarityId).toList());
    }

    private static List<Pull> ofKind(PullKind pullKind, List<Pull> pulls) {
        return pulls.stream().filter(pull -> pull.kind() == pullKind).toList();
    }

    private static CurrencyTransaction transaction(long userId, BigDecimal amount, CurrencyTransactionReason reason) {
        return CurrencyTransactionBuilder.builder()
                .userId(userId)
                .amount(amount)
                .reason(reason)
                .build();
    }

    private int countPrestiges(long userId) {
        return prestigeCoreRepository.findByUserIds(List.of(userId)).size();
    }

    private PlayerGacha gachaOf(long userId) {
        GachaSettings gachaSettings = gachaSettingsCoreRepository.find();
        int timesPrestiged = countPrestiges(userId);
        Map<Long, Integer> items = gachaItemCoreRepository.countByRarityId();
        Map<Long, Long> owned = ownedItemCoreRepository.findByUserId(userId).stream()
                .collect(Collectors.groupingBy(ownedItem -> ownedItem.item().rarityId(), Collectors.counting()));
        Map<Long, Integer> waitingCreations = waitingCreationCoreRepository.countByRarityId(userId);
        return PlayerGachaBuilder.builder()
                .balance(currencyService.getBalance(userId))
                .freePulls(freePullCoreRepository.count(userId))
                .bonusPercent(gachaSettings.bonusPercentAfter(timesPrestiged))
                .nextBonusPercent(gachaSettings.bonusPercentAfter(timesPrestiged + 1))
                .gachaSettings(gachaSettings)
                .rarities(rarityCoreRepository.findAll().stream()
                        .map(rarity -> RarityProgressBuilder.builder()
                                .rarity(rarity)
                                .items(items.getOrDefault(rarity.id(), 0))
                                .owned(owned.getOrDefault(rarity.id(), 0L).intValue())
                                .waitingCreations(waitingCreations.getOrDefault(rarity.id(), 0))
                                .build())
                        .toList())
                .build();
    }

    public void requireParticipant(long userId) {
        if (!userService.findById(userId).map(User::metaGameOptIn).orElse(false)) {
            throw new MetaGameOffException();
        }
    }
}
