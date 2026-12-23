package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementLevelProgress;
import com.ass.domain.achievement.AchievementLevelProgressBuilder;
import com.ass.domain.achievement.AchievementProgress;
import com.ass.domain.achievement.AchievementProgressBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.domain.achievement.PlayerAchievementsBuilder;
import com.ass.domain.achievement.PrestigeProgress;
import com.ass.domain.achievement.PrestigeProgressBuilder;
import com.ass.domain.queue.Activity;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementSettingsCoreRepository;
import com.ass.services.CurrencyService;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** A player's own achievements page: everything they have, and everything they can still unlock. */
@Service
public class AchievementProgressService {

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private AchievementSettingsCoreRepository achievementSettingsCoreRepository;

    @Autowired
    private PlayerStandingService playerStandingService;

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private CurrencyService currencyService;

    @Transactional(readOnly = true)
    public PlayerAchievements getAchievements(long userId) {
        playerStandingService.requireParticipant(userId);
        PlayerStanding standing =
                playerStandingService.findStandings(List.of(userId)).get(userId);
        List<Activity> activities = queueFacade.listAllActivities();
        List<AchievementProgress> achievements = new ArrayList<>();
        int secretsLeft = 0;
        for (AchievementRule achievementRule : achievementRuleCoreRepository.findAll()) {
            for (Activity activity : activitiesOf(achievementRule, activities)) {
                AchievementProgress progress = progress(achievementRule, activity, standing);
                if (!progress.levels().isEmpty()) {
                    achievements.add(progress);
                }
                if (achievementRule.secret() && isOpen(achievementRule, activity)) {
                    secretsLeft +=
                            achievementRule.levels().size() - progress.levels().size();
                }
            }
        }
        return PlayerAchievementsBuilder.builder()
                .balance(currencyService.getBalance(userId))
                .prestige(prestigeProgress(standing))
                .achievements(achievements)
                .secretsLeft(secretsLeft)
                .build();
    }

    private PrestigeProgress prestigeProgress(PlayerStanding standing) {
        AchievementSettings achievementSettings = achievementSettingsCoreRepository.find();
        return PrestigeProgressBuilder.builder()
                .timesPrestiged(standing.timesPrestiged())
                .unlocksThisRun(standing.unlocksThisRun())
                .threshold(achievementSettings.prestigeThreshold())
                .reward(achievementSettings.prestigeReward())
                .build();
    }

    /** One line per activity the rule counts on separately; a single null when it is not about one activity. */
    static List<Activity> activitiesOf(AchievementRule achievementRule, List<Activity> activities) {
        if (achievementRule.scope() == AchievementScope.ANY_ACTIVITY) {
            return activities;
        }
        return Collections.singletonList(activities.stream()
                .filter(activity -> activity.id().equals(achievementRule.activityId()))
                .findFirst()
                .orElse(null));
    }

    /** Whether there is still something to unlock: neither the rule nor its activity is off. */
    static boolean isOpen(AchievementRule achievementRule, Activity activity) {
        return achievementRule.enabled() && (activity == null || activity.enabled());
    }

    /** @param unlock what a player has of the level: with what it paid them, which may differ from what it pays now */
    static AchievementLevelProgress levelProgress(AchievementLevel level, Optional<AchievementUnlock> unlock) {
        return AchievementLevelProgressBuilder.builder()
                .threshold(level.threshold())
                .reward(unlock.map(AchievementUnlock::reward).orElse(level.reward()))
                .unlockedAt(unlock.map(AchievementUnlock::unlockedAt).orElse(null))
                .build();
    }

    // While the rule or its activity is off, nothing more can be unlocked: only what the player has is left to show.
    // Of a secret rule that is all they ever see.
    private static AchievementProgress progress(
            AchievementRule achievementRule, Activity activity, PlayerStanding standing) {
        Long activityId = activity == null ? null : activity.id();
        boolean open = isOpen(achievementRule, activity);
        List<AchievementLevelProgress> levels = new ArrayList<>();
        for (AchievementLevel level : achievementRule.levels()) {
            Optional<AchievementUnlock> unlock = standing.unlockOf(level.id(), activityId);
            if (unlock.isPresent() || (open && !achievementRule.secret())) {
                levels.add(levelProgress(level, unlock));
            }
        }
        return AchievementProgressBuilder.builder()
                .ruleId(achievementRule.id())
                .name(achievementRule.name())
                .statistic(achievementRule.statistic())
                .scope(achievementRule.scope())
                .activityId(activityId)
                .activityName(activity == null ? null : activity.name())
                .resetsAfterPrestige(achievementRule.resetsAfterPrestige())
                .secret(achievementRule.secret())
                .value(AchievementCalculator.value(
                        achievementRule.statistic(), activityId, standing.totalsFor(achievementRule)))
                .levels(levels)
                .build();
    }
}
