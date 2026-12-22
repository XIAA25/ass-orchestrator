package com.ass.achievements;

import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsOverview;
import com.ass.domain.achievement.AchievementSettingsOverviewBuilder;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.domain.achievement.PrestigeBuilder;
import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.queue.Activity;
import com.ass.domain.user.User;
import com.ass.exceptions.InvalidAchievementSettingsException;
import com.ass.exceptions.MetaGameOffException;
import com.ass.exceptions.PrestigeNotAvailableException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementSettingsCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import com.ass.genericrepositories.PrestigeCoreRepository;
import com.ass.services.CurrencyService;
import com.ass.services.UserService;
import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Prestiging, and what the admin sets about it (achievements spec, A-D4). */
@Service
public class PrestigeService {

    static final int THRESHOLD_MAX = 1000;
    static final int REWARD_MAX = 1_000_000;

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private AchievementSettingsCoreRepository achievementSettingsCoreRepository;

    @Autowired
    private PrestigeCoreRepository prestigeCoreRepository;

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private AchievementCheckService achievementCheckService;

    @Autowired
    private AchievementProgressService achievementProgressService;

    @Autowired
    private PlayerStandingService playerStandingService;

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private UserService userService;

    @Autowired
    private CurrencyService currencyService;

    @Autowired
    private Clock clock;

    /** Under the lock: of two requests at the same moment, the second finds a new run without unlocks and is refused. */
    @Transactional
    public PlayerAchievements prestige(long userId) {
        metaGameCoreRepository.lockMetaGame();
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!user.metaGameOptIn()) {
            throw new MetaGameOffException();
        }
        List<Long> userIds = List.of(userId);
        // First what the run that ends still has to unlock: a cycle may have ended a moment ago.
        achievementCheckService.checkPlayers(userIds);
        AchievementSettings achievementSettings = achievementSettingsCoreRepository.find();
        int unlocksThisRun =
                playerStandingService.findStandings(userIds).get(userId).unlocksThisRun();
        if (unlocksThisRun < achievementSettings.prestigeThreshold()) {
            throw new PrestigeNotAvailableException(unlocksThisRun, achievementSettings.prestigeThreshold());
        }
        prestigeCoreRepository.save(PrestigeBuilder.builder()
                .userId(userId)
                .reward(achievementSettings.prestigeReward())
                .prestigedAt(clock.instant())
                .build());
        currencyService.pay(List.of(CurrencyTransactionBuilder.builder()
                .userId(userId)
                .amount(achievementSettings.prestigeReward())
                .reason(CurrencyTransactionReason.PRESTIGE)
                .build()));
        // Then what the prestige itself unlocks: "times prestiged".
        achievementCheckService.checkPlayers(userIds);
        return achievementProgressService.getAchievements(userId);
    }

    @Transactional(readOnly = true)
    public AchievementSettingsOverview getSettings() {
        return overview(achievementSettingsCoreRepository.find());
    }

    @Transactional
    public AchievementSettingsOverview updateSettings(AchievementSettings achievementSettings) {
        metaGameCoreRepository.lockMetaGame();
        requireBetweenOneAnd(
                THRESHOLD_MAX, achievementSettings.prestigeThreshold(), "The number of achievements for a prestige");
        requireBetweenOneAnd(REWARD_MAX, achievementSettings.prestigeReward(), "The prestige reward");
        return overview(achievementSettingsCoreRepository.save(achievementSettings));
    }

    private AchievementSettingsOverview overview(AchievementSettings achievementSettings) {
        List<Activity> activities = queueFacade.listAllActivities();
        int offeredPerRun = 0;
        for (AchievementRule achievementRule : achievementRuleCoreRepository.findAll()) {
            if (achievementRule.resetsAfterPrestige()) {
                long open = AchievementProgressService.activitiesOf(achievementRule, activities).stream()
                        .filter(activity -> AchievementProgressService.isOpen(achievementRule, activity))
                        .count();
                offeredPerRun += (int) open * achievementRule.levels().size();
            }
        }
        return AchievementSettingsOverviewBuilder.builder()
                .achievementSettings(achievementSettings)
                .offeredPerRun(offeredPerRun)
                .build();
    }

    private static void requireBetweenOneAnd(int maximum, int value, String what) {
        if (value < 1 || value > maximum) {
            throw new InvalidAchievementSettingsException(String.format("%s must be between 1 and %d", what, maximum));
        }
    }
}
