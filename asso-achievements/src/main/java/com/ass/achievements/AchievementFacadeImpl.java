package com.ass.achievements;

import com.ass.domain.achievement.AchievementPreview;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.domain.achievement.PlayerAchievements;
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
    private AchievementCheckService achievementCheckService;

    @Autowired
    private AchievementProgressService achievementProgressService;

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
    public void checkPlayers(Collection<Long> userIds) {
        achievementCheckService.checkPlayers(userIds);
    }

    @Override
    public PlayerAchievements getAchievements(long userId) {
        return achievementProgressService.getAchievements(userId);
    }
}
