package com.ass.queue;

import com.ass.domain.currency.CurrencyTransaction;
import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.queue.Activity;
import com.ass.domain.queue.Play;
import com.ass.domain.user.User;
import com.ass.genericrepositories.ActivityCoreRepository;
import com.ass.genericrepositories.QueueSettingsCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** What counted cycles pay (gacha spec, G-D7). */
@Service
public class CycleCoinsService {

    @Autowired
    private ActivityCoreRepository activityCoreRepository;

    @Autowired
    private QueueSettingsCoreRepository queueSettingsCoreRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private CurrencyService currencyService;

    /**
     * Pays the players who take part in the meta-game now; the others earn nothing, also not later. In the transaction
     * that stores the plays, so a cycle is never stored without its coins.
     */
    void pay(List<Play> countedPlays) {
        Set<Long> participantIds = userService
                .findAllByIds(countedPlays.stream().map(Play::userId).toList())
                .stream()
                .filter(User::metaGameOptIn)
                .map(User::id)
                .collect(Collectors.toSet());
        Map<Long, Activity> activities =
                activityCoreRepository.findAll().stream().collect(Collectors.toMap(Activity::id, activity -> activity));
        int defaultCoins = queueSettingsCoreRepository.find().coinsPerCycle();
        List<CurrencyTransaction> payments = new ArrayList<>();
        for (Play play : countedPlays) {
            Integer ownCoins = activities.get(play.activityId()).coinsPerCycle();
            int coins = ownCoins == null ? defaultCoins : ownCoins;
            if (coins > 0 && participantIds.contains(play.userId())) {
                payments.add(CurrencyTransactionBuilder.builder()
                        .userId(play.userId())
                        .amount(coins)
                        .reason(CurrencyTransactionReason.CYCLE)
                        .build());
            }
        }
        currencyService.pay(payments);
    }
}
