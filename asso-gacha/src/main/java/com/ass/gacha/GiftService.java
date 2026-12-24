package com.ass.gacha;

import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.gacha.Gift;
import com.ass.domain.gacha.GiftBuilder;
import com.ass.domain.gacha.GiftKind;
import com.ass.domain.user.User;
import com.ass.exceptions.GiftNotAllowedException;
import com.ass.exceptions.InvalidGiftException;
import com.ass.exceptions.RarityNotFoundException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.genericrepositories.FreePullCoreRepository;
import com.ass.genericrepositories.GiftCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.genericrepositories.RarityCoreRepository;
import com.ass.genericrepositories.WaitingCreationCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.Collections;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What an admin gives a player, and the notice that tells them, until they close it (gacha spec, G-D12). */
@Service
public class GiftService {

    static final int COINS_MAX = 1_000_000;
    static final int FREE_PULLS_MAX = 1000;
    static final int CREATIONS_MAX = 100;

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private GiftCoreRepository giftCoreRepository;

    @Autowired
    private FreePullCoreRepository freePullCoreRepository;

    @Autowired
    private WaitingCreationCoreRepository waitingCreationCoreRepository;

    @Autowired
    private RarityCoreRepository rarityCoreRepository;

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private UserService userService;

    @Autowired
    private PullService pullService;

    @Autowired
    private Clock clock;

    @Transactional
    public void giveCoins(long userId, int amount) {
        prepare(userId, amount, COINS_MAX);
        currencyService.pay(List.of(CurrencyTransactionBuilder.builder()
                .userId(userId)
                .amount(BigDecimal.valueOf(amount))
                .reason(CurrencyTransactionReason.GIFT)
                .build()));
        remember(userId, GiftKind.COINS, amount, null);
    }

    @Transactional
    public void giveFreePulls(long userId, int amount) {
        prepare(userId, amount, FREE_PULLS_MAX);
        freePullCoreRepository.add(userId, amount);
        remember(userId, GiftKind.FREE_PULLS, amount, null);
    }

    @Transactional
    public void giveCreations(long userId, long rarityId, int amount) {
        prepare(userId, amount, CREATIONS_MAX);
        if (rarityCoreRepository.findAll().stream()
                .noneMatch(rarity -> rarity.id().equals(rarityId))) {
            throw new RarityNotFoundException(rarityId);
        }
        waitingCreationCoreRepository.add(userId, Collections.nCopies(amount, rarityId));
        remember(userId, GiftKind.CREATIONS, amount, rarityId);
    }

    @Transactional(readOnly = true)
    public List<Gift> listUnseen(long userId) {
        pullService.requireParticipant(userId);
        return giftCoreRepository.findUnseen(userId);
    }

    @Transactional
    public void markSeen(long userId, long lastGiftId) {
        pullService.requireParticipant(userId);
        giftCoreRepository.markSeen(userId, lastGiftId, clock.instant());
    }

    /** Takes the lock, so a rarity can't be removed while creations of it are given. */
    private void prepare(long userId, int amount, int max) {
        metaGameCoreRepository.lockMetaGame();
        if (amount < 1 || amount > max) {
            throw new InvalidGiftException(String.format("The amount must be between 1 and %d", max));
        }
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!user.metaGameOptIn() || user.isBanned()) {
            throw new GiftNotAllowedException(user.username());
        }
    }

    private void remember(long userId, GiftKind giftKind, int amount, Long rarityId) {
        giftCoreRepository.add(GiftBuilder.builder()
                .userId(userId)
                .kind(giftKind)
                .amount(amount)
                .rarityId(rarityId)
                .build());
    }
}
