package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevelProgress;
import com.ass.domain.achievement.AchievementLevelProgressBuilder;
import com.ass.domain.achievement.AchievementProgress;
import com.ass.domain.achievement.AchievementProgressBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.domain.achievement.PlayerAchievementsBuilder;
import com.ass.domain.queue.Activity;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.user.User;
import com.ass.exceptions.MetaGameOffException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A player's own achievements page: everything they have, and everything they can still unlock. */
@Service
public class AchievementProgressService {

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

    @Transactional(readOnly = true)
    public PlayerAchievements getAchievements(long userId) {
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!user.metaGameOptIn()) {
            throw new MetaGameOffException();
        }
        List<Long> userIds = List.of(userId);
        List<CycleTotals> plays = queueFacade.sumCycles(userIds);
        List<AchievementUnlock> unlocks = achievementUnlockCoreRepository.findByUserIds(userIds);
        List<Activity> activities = queueFacade.listAllActivities();
        List<AchievementProgress> achievements = new ArrayList<>();
        for (AchievementRule achievementRule : achievementRuleCoreRepository.findAll()) {
            for (Activity activity : activitiesOf(achievementRule, activities)) {
                AchievementProgress progress = progress(achievementRule, activity, plays, unlocks);
                if (!progress.levels().isEmpty()) {
                    achievements.add(progress);
                }
            }
        }
        return PlayerAchievementsBuilder.builder()
                .balance(currencyService.getBalance(userId))
                .achievements(achievements)
                .build();
    }

    /** One line per activity the rule counts on separately; a single null when it is not about one activity. */
    private static List<Activity> activitiesOf(AchievementRule achievementRule, List<Activity> activities) {
        if (achievementRule.scope() == AchievementScope.ANY_ACTIVITY) {
            return activities;
        }
        return Collections.singletonList(activities.stream()
                .filter(activity -> activity.id().equals(achievementRule.activityId()))
                .findFirst()
                .orElse(null));
    }

    // While the rule or its activity is off, nothing more can be unlocked: only what the player has is left to show.
    private static AchievementProgress progress(
            AchievementRule achievementRule,
            Activity activity,
            List<CycleTotals> plays,
            List<AchievementUnlock> unlocks) {
        Long activityId = activity == null ? null : activity.id();
        boolean open = achievementRule.enabled() && (activity == null || activity.enabled());
        List<AchievementLevelProgress> levels = achievementRule.levels().stream()
                .map(level -> unlocks.stream()
                        .filter(unlock ->
                                unlock.levelId().equals(level.id()) && Objects.equals(unlock.activityId(), activityId))
                        .findFirst()
                        .map(unlock -> AchievementLevelProgressBuilder.builder()
                                .threshold(level.threshold())
                                .reward(unlock.reward())
                                .unlockedAt(unlock.unlockedAt())
                                .build())
                        .orElseGet(() -> AchievementLevelProgressBuilder.builder()
                                .threshold(level.threshold())
                                .reward(level.reward())
                                .build()))
                .filter(level -> open || level.unlockedAt() != null)
                .toList();
        return AchievementProgressBuilder.builder()
                .ruleId(achievementRule.id())
                .name(achievementRule.name())
                .statistic(achievementRule.statistic())
                .scope(achievementRule.scope())
                .activityId(activityId)
                .activityName(activity == null ? null : activity.name())
                .value(AchievementCalculator.value(achievementRule.statistic(), activityId, plays))
                .levels(levels)
                .build();
    }
}
