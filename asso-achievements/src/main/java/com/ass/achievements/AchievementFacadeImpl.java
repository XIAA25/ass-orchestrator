package com.ass.achievements;

import com.ass.domain.achievement.AchievementPreview;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsOverview;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.domain.achievement.PlayerProfile;
import com.ass.domain.achievement.UnseenUnlock;
import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.domain.user.User;
import com.ass.facades.AchievementFacade;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AchievementFacadeImpl implements AchievementFacade {

    @Autowired
    private AchievementRuleService achievementRuleService;

    @Autowired
    private AchievementGivingService achievementGivingService;

    @Autowired
    private AchievementCheckService achievementCheckService;

    @Autowired
    private AchievementProgressService achievementProgressService;

    @Autowired
    private PrestigeService prestigeService;

    @Autowired
    private LeaderboardService leaderboardService;

    @Autowired
    private UnlockNoticeService unlockNoticeService;

    @Override
    public List<AchievementRuleOverview> listRules() {
        return achievementRuleService.listRules();
    }

    @Override
    public AchievementRuleOverview createRule(AchievementRule achievementRule) {
        return achievementRuleService.saveRule(achievementRule);
    }

    @Override
    public AchievementRuleOverview updateRule(AchievementRule achievementRule) {
        return achievementRuleService.saveRule(achievementRule);
    }

    @Override
    public AchievementPreview previewRule(AchievementRule achievementRule) {
        return achievementRuleService.previewRule(achievementRule);
    }

    @Override
    public List<User> listCandidates(long ruleId) {
        return achievementGivingService.listCandidates(ruleId);
    }

    @Override
    public void giveAchievement(long ruleId, long userId) {
        achievementGivingService.give(ruleId, userId);
    }

    @Override
    public void checkPlayers(Collection<Long> userIds) {
        achievementCheckService.checkPlayers(userIds);
    }

    @Override
    public PlayerAchievements getAchievements(long userId) {
        return achievementProgressService.getAchievements(userId);
    }

    @Override
    public List<UnseenUnlock> listUnseenUnlocks(long userId) {
        return unlockNoticeService.listUnseen(userId);
    }

    @Override
    public void markUnlocksSeen(long userId, long lastUnlockId) {
        unlockNoticeService.markSeen(userId, lastUnlockId);
    }

    @Override
    public List<LeaderboardEntry> getAchievementLeaderboard(long viewerId) {
        return leaderboardService.getAchievementLeaderboard(viewerId);
    }

    @Override
    public List<LeaderboardEntry> getPrestigeLeaderboard(long viewerId) {
        return leaderboardService.getPrestigeLeaderboard(viewerId);
    }

    @Override
    public PlayerProfile getPlayer(long viewerId, long playerId) {
        return leaderboardService.getPlayer(viewerId, playerId);
    }

    @Override
    public PlayerAchievements prestige(long userId) {
        return prestigeService.prestige(userId);
    }

    @Override
    public AchievementSettingsOverview getSettings() {
        return prestigeService.getSettings();
    }

    @Override
    public AchievementSettingsOverview updateSettings(AchievementSettings achievementSettings) {
        return prestigeService.updateSettings(achievementSettings);
    }
}
