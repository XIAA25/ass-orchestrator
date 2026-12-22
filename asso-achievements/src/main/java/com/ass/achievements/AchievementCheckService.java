package com.ass.achievements;

import com.ass.achievements.AchievementCalculator.Achievement;
import com.ass.achievements.AchievementCalculator.ReachedAchievement;
import com.ass.domain.achievement.AchievementPreview;
import com.ass.domain.achievement.AchievementPreviewBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.AchievementUnlockBuilder;
import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.user.User;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Compares what players reached, read from their plays, with what they have, then stores and pays the difference
 * (achievements spec, A-D9). Under the meta-game lock, so two checks at the same moment never unlock or pay twice.
 */
@Service
public class AchievementCheckService {

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private AchievementUnlockCoreRepository achievementUnlockCoreRepository;

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private UserService userService;

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private Clock clock;

    @Transactional
    public void checkPlayers(Collection<Long> userIds) {
        metaGameCoreRepository.lockMetaGame();
        unlock(achievementRuleCoreRepository.findAll(), userService.findAllByIds(userIds));
    }

    @Transactional
    public void checkEveryone() {
        metaGameCoreRepository.lockMetaGame();
        unlock(achievementRuleCoreRepository.findAll(), userService.listUsers());
    }

    /** For a rule just saved, in the transaction that saved it, which holds the lock. */
    @Transactional
    public void checkRule(AchievementRule achievementRule) {
        unlock(List.of(achievementRule), userService.listUsers());
    }

    /** What {@link #checkRule} would unlock. Changes nothing, so it does not lock. */
    @Transactional(readOnly = true)
    public AchievementPreview preview(AchievementRule achievementRule) {
        List<AchievementUnlock> missing = missing(List.of(achievementRule), userService.listUsers());
        return AchievementPreviewBuilder.builder()
                .achievements(missing.size())
                .players((int) missing.stream()
                        .map(AchievementUnlock::userId)
                        .distinct()
                        .count())
                .reward(missing.stream().mapToLong(AchievementUnlock::reward).sum())
                .build();
    }

    private void unlock(List<AchievementRule> achievementRules, List<User> users) {
        List<AchievementUnlock> missing = missing(achievementRules, users);
        achievementUnlockCoreRepository.saveAll(missing);
        currencyService.pay(missing.stream()
                .map(unlock -> CurrencyTransactionBuilder.builder()
                        .userId(unlock.userId())
                        .amount(unlock.reward())
                        .reason(CurrencyTransactionReason.ACHIEVEMENT)
                        .build())
                .toList());
    }

    private List<AchievementUnlock> missing(List<AchievementRule> achievementRules, List<User> users) {
        List<AchievementRule> enabledRules =
                achievementRules.stream().filter(AchievementRule::enabled).toList();
        List<Long> userIds =
                users.stream().filter(User::metaGameOptIn).map(User::id).toList();
        if (enabledRules.isEmpty() || userIds.isEmpty()) {
            return List.of();
        }
        Map<Long, List<CycleTotals>> playsByUser =
                queueFacade.sumCycles(userIds).stream().collect(Collectors.groupingBy(CycleTotals::userId));
        Map<Long, Set<Achievement>> unlockedByUser = achievementUnlockCoreRepository.findByUserIds(userIds).stream()
                .collect(Collectors.groupingBy(
                        AchievementUnlock::userId,
                        Collectors.mapping(
                                unlock -> new Achievement(unlock.levelId(), unlock.activityId()), Collectors.toSet())));
        Instant now = clock.instant();
        List<AchievementUnlock> missing = new ArrayList<>();
        // Whoever has no cycles reached nothing: every level is at least 1.
        playsByUser.forEach((userId, plays) -> {
            Set<Achievement> unlocked = unlockedByUser.getOrDefault(userId, Set.of());
            for (AchievementRule achievementRule : enabledRules) {
                for (ReachedAchievement reached :
                        AchievementCalculator.newlyReached(achievementRule, plays, unlocked)) {
                    missing.add(AchievementUnlockBuilder.builder()
                            .userId(userId)
                            .levelId(reached.achievement().levelId())
                            .activityId(reached.achievement().activityId())
                            .reward(reached.reward())
                            .unlockedAt(now)
                            .build());
                }
            }
        });
        return missing;
    }
}
