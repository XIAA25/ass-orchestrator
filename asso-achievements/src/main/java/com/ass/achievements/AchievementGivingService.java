package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.AchievementUnlockBuilder;
import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.user.User;
import com.ass.exceptions.AchievementNotGivableException;
import com.ass.exceptions.AchievementRuleNotFoundException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Achievements an admin gives by hand (achievements spec, A-D11): once per player, and never taken back. */
@Service
public class AchievementGivingService {

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private AchievementUnlockCoreRepository achievementUnlockCoreRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private Clock clock;

    /** Who can still get it, sorted by username. */
    @Transactional(readOnly = true)
    public List<User> listCandidates(long ruleId) {
        AchievementLevel level = requireGivable(ruleId).levels().getFirst();
        List<User> participants = userService.listUsers().stream()
                .filter(AchievementGivingService::takesPart)
                .toList();
        Set<Long> havingIt = whoHas(level, participants);
        return participants.stream()
                .filter(user -> !havingIt.contains(user.id()))
                .toList();
    }

    /** Under the lock: of two requests at the same moment, the second finds that the player has it and is refused. */
    @Transactional
    public void give(long ruleId, long userId) {
        metaGameCoreRepository.lockMetaGame();
        AchievementLevel level = requireGivable(ruleId).levels().getFirst();
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!takesPart(user)) {
            throw new AchievementNotGivableException(
                    String.format("%s is banned or has the meta-game off", user.username()));
        }
        if (!whoHas(level, List.of(user)).isEmpty()) {
            throw new AchievementNotGivableException(String.format("%s already has this achievement", user.username()));
        }
        achievementUnlockCoreRepository.saveAll(List.of(AchievementUnlockBuilder.builder()
                .userId(userId)
                .levelId(level.id())
                .reward(level.reward())
                .unlockedAt(clock.instant())
                .build()));
        currencyService.pay(List.of(CurrencyTransactionBuilder.builder()
                .userId(userId)
                .amount(BigDecimal.valueOf(level.reward()))
                .reason(CurrencyTransactionReason.ACHIEVEMENT)
                .build()));
    }

    private AchievementRule requireGivable(long ruleId) {
        AchievementRule achievementRule = achievementRuleCoreRepository
                .findById(ruleId)
                .orElseThrow(() -> new AchievementRuleNotFoundException(ruleId));
        if (achievementRule.statistic() != AchievementStatistic.GIVEN_BY_ADMIN) {
            throw new AchievementNotGivableException("Players unlock this achievement themselves");
        }
        if (!achievementRule.enabled()) {
            throw new AchievementNotGivableException("This achievement is off. Switch it on first");
        }
        return achievementRule;
    }

    private static boolean takesPart(User user) {
        return user.metaGameOptIn() && !user.isBanned();
    }

    private Set<Long> whoHas(AchievementLevel level, List<User> users) {
        return achievementUnlockCoreRepository
                .findByUserIds(users.stream().map(User::id).toList())
                .stream()
                .filter(unlock -> unlock.levelId().equals(level.id()))
                .map(AchievementUnlock::userId)
                .collect(Collectors.toSet());
    }
}
