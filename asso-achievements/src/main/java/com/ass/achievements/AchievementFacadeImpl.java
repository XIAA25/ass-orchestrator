package com.ass.achievements;

import com.ass.domain.achievement.AchievementRule;
import com.ass.facades.AchievementFacade;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AchievementFacadeImpl implements AchievementFacade {

    @Autowired
    private AchievementRuleService achievementRuleService;

    @Override
    public List<AchievementRule> listRules() {
        return achievementRuleService.listRules();
    }

    @Override
    public AchievementRule createRule(AchievementRule achievementRule) {
        return achievementRuleService.saveRule(achievementRule);
    }

    @Override
    public AchievementRule updateRule(AchievementRule achievementRule) {
        return achievementRuleService.saveRule(achievementRule);
    }
}
