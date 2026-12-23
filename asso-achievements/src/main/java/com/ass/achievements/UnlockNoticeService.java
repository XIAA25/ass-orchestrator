package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.UnseenUnlock;
import com.ass.domain.achievement.UnseenUnlockBuilder;
import com.ass.domain.queue.Activity;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import java.time.Clock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The notice that tells a player what they unlocked, until they close it (achievements spec, A-D12). */
@Service
public class UnlockNoticeService {

    @Autowired
    private AchievementUnlockCoreRepository achievementUnlockCoreRepository;

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private PlayerStandingService playerStandingService;

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private Clock clock;

    @Transactional(readOnly = true)
    public List<UnseenUnlock> listUnseen(long userId) {
        playerStandingService.requireParticipant(userId);
        List<AchievementUnlock> unlocks = achievementUnlockCoreRepository.findUnseen(userId);
        // Every open page asks this every few seconds, and nearly always there is nothing.
        if (unlocks.isEmpty()) {
            return List.of();
        }
        Map<Long, AchievementRule> rulesByLevel = new HashMap<>();
        Map<Long, AchievementLevel> levels = new HashMap<>();
        for (AchievementRule achievementRule : achievementRuleCoreRepository.findAll()) {
            for (AchievementLevel level : achievementRule.levels()) {
                rulesByLevel.put(level.id(), achievementRule);
                levels.put(level.id(), level);
            }
        }
        Map<Long, String> activityNames =
                queueFacade.listAllActivities().stream().collect(Collectors.toMap(Activity::id, Activity::name));
        return unlocks.stream()
                .map(unlock -> unseenUnlock(
                        unlock,
                        rulesByLevel.get(unlock.levelId()),
                        levels.get(unlock.levelId()),
                        activityNames.get(unlock.activityId())))
                .toList();
    }

    /** Up to the last one the notice showed: one that was unlocked while the player read it is still announced. */
    @Transactional
    public void markSeen(long userId, long lastUnlockId) {
        playerStandingService.requireParticipant(userId);
        achievementUnlockCoreRepository.markSeen(userId, lastUnlockId, clock.instant());
    }

    private static UnseenUnlock unseenUnlock(
            AchievementUnlock unlock, AchievementRule achievementRule, AchievementLevel level, String activityName) {
        return UnseenUnlockBuilder.builder()
                .unlockId(unlock.id())
                .name(achievementRule.name())
                .statistic(achievementRule.statistic())
                .scope(achievementRule.scope())
                .activityName(activityName)
                .threshold(level.threshold())
                .reward(unlock.reward())
                .build();
    }
}
