package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementLevelProgress;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.PlayerProfile;
import com.ass.domain.achievement.PlayerProfileBuilder;
import com.ass.domain.achievement.UnlockedAchievement;
import com.ass.domain.achievement.UnlockedAchievementBuilder;
import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.domain.queue.Activity;
import com.ass.domain.user.User;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import com.ass.genericrepositories.PrestigeCoreRepository;
import com.ass.services.LeaderboardRanker;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What players see of each other (achievements spec, A-D5 and A-D6). */
@Service
public class LeaderboardService {

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private AchievementUnlockCoreRepository achievementUnlockCoreRepository;

    @Autowired
    private PrestigeCoreRepository prestigeCoreRepository;

    @Autowired
    private PlayerStandingService playerStandingService;

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private LeaderboardRanker leaderboardRanker;

    /** By permanent achievements only: the others start over after a prestige. */
    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getAchievementLeaderboard(long viewerId) {
        playerStandingService.requireParticipant(viewerId);
        return leaderboardRanker.rank(achievementUnlockCoreRepository.findPermanentScores());
    }

    @Transactional(readOnly = true)
    public List<LeaderboardEntry> getPrestigeLeaderboard(long viewerId) {
        playerStandingService.requireParticipant(viewerId);
        return leaderboardRanker.rank(prestigeCoreRepository.findScores());
    }

    @Transactional(readOnly = true)
    public PlayerProfile getPlayer(long viewerId, long playerId) {
        playerStandingService.requireParticipant(viewerId);
        User player = leaderboardRanker.requireVisiblePlayer(playerId);
        Map<Long, PlayerStanding> standings = playerStandingService.findStandings(List.of(viewerId, playerId));
        PlayerStanding viewerStanding = standings.get(viewerId);
        PlayerStanding playerStanding = standings.get(playerId);
        List<Activity> activities = queueFacade.listAllActivities();
        List<UnlockedAchievement> achievements = new ArrayList<>();
        int hiddenSecrets = 0;
        for (AchievementRule achievementRule : achievementRuleCoreRepository.findAll()) {
            for (Activity activity : AchievementProgressService.activitiesOf(achievementRule, activities)) {
                Long activityId = activity == null ? null : activity.id();
                List<AchievementLevelProgress> levels = new ArrayList<>();
                for (AchievementLevel level : achievementRule.levels()) {
                    Optional<AchievementUnlock> unlock = playerStanding.unlockOf(level.id(), activityId);
                    if (unlock.isEmpty()) {
                        continue;
                    }
                    if (achievementRule.secret()
                            && viewerStanding.unlockOf(level.id(), activityId).isEmpty()) {
                        hiddenSecrets++;
                    } else {
                        levels.add(AchievementProgressService.levelProgress(level, unlock));
                    }
                }
                if (!levels.isEmpty()) {
                    achievements.add(unlockedAchievement(achievementRule, activity, levels));
                }
            }
        }
        return PlayerProfileBuilder.builder()
                .userId(playerId)
                .username(player.username())
                .permanentAchievements(playerStanding.unlocks().size() - playerStanding.unlocksThisRun())
                .timesPrestiged(playerStanding.timesPrestiged())
                .achievements(achievements)
                .hiddenSecrets(hiddenSecrets)
                .build();
    }

    private static UnlockedAchievement unlockedAchievement(
            AchievementRule achievementRule, Activity activity, List<AchievementLevelProgress> levels) {
        return UnlockedAchievementBuilder.builder()
                .ruleId(achievementRule.id())
                .name(achievementRule.name())
                .statistic(achievementRule.statistic())
                .scope(achievementRule.scope())
                .activityId(activity == null ? null : activity.id())
                .activityName(activity == null ? null : activity.name())
                .resetsAfterPrestige(achievementRule.resetsAfterPrestige())
                .secret(achievementRule.secret())
                .levels(levels)
                .build();
    }
}
