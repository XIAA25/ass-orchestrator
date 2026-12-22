package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.exceptions.InvalidAchievementRuleException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import java.util.Comparator;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the admin manages: the rules that say which achievements exist. */
@Service
public class AchievementRuleService {

    static final int NAME_MAX_LENGTH = 80;
    static final int LEVELS_MAX = 20;
    static final int THRESHOLD_MAX = 1_000_000;
    static final int REWARD_MAX = 1_000_000;

    @Autowired
    private AchievementRuleCoreRepository achievementRuleCoreRepository;

    @Autowired
    private QueueFacade queueFacade;

    public List<AchievementRule> listRules() {
        return achievementRuleCoreRepository.findAll();
    }

    /** Creates (null id) or updates a rule. */
    @Transactional
    public AchievementRule saveRule(AchievementRule achievementRule) {
        achievementRuleCoreRepository.lockMetaGame();
        requireValidScope(achievementRule);
        return achievementRuleCoreRepository.save(AchievementRuleBuilder.builder(achievementRule)
                .name(validName(achievementRule.name()))
                .levels(validLevels(achievementRule.levels()))
                .build());
    }

    private static String validName(String name) {
        String trimmed = name.trim();
        if (trimmed.isEmpty() || trimmed.length() > NAME_MAX_LENGTH) {
            throw new InvalidAchievementRuleException(
                    String.format("The achievement's name must be 1 to %d characters", NAME_MAX_LENGTH));
        }
        return trimmed;
    }

    private void requireValidScope(AchievementRule achievementRule) {
        AchievementScope scope = achievementRule.scope();
        if (achievementRule.statistic().isScoped() != (scope != null)) {
            throw new InvalidAchievementRuleException(
                    scope == null
                            ? "Choose on which activities this counts"
                            : "This statistic is not about particular activities");
        }
        if ((scope == AchievementScope.ONE_ACTIVITY) != (achievementRule.activityId() != null)) {
            throw new InvalidAchievementRuleException("Choose an activity only when it counts on one activity");
        }
        if (achievementRule.activityId() != null) {
            // Throws when it does not exist. One that is off is fine: its past plays still count (A-D7).
            queueFacade.getActivity(achievementRule.activityId());
        }
    }

    private static List<AchievementLevel> validLevels(List<AchievementLevel> levels) {
        if (levels.isEmpty() || levels.size() > LEVELS_MAX) {
            throw new InvalidAchievementRuleException(String.format("An achievement needs 1 to %d levels", LEVELS_MAX));
        }
        for (AchievementLevel level : levels) {
            requireBetweenOneAnd(THRESHOLD_MAX, level.threshold(), "What a level must reach");
            requireBetweenOneAnd(REWARD_MAX, level.reward(), "A reward");
        }
        if (levels.stream().map(AchievementLevel::threshold).distinct().count() < levels.size()) {
            throw new InvalidAchievementRuleException("Two levels can't reach the same number");
        }
        return levels.stream()
                .sorted(Comparator.comparingInt(AchievementLevel::threshold))
                .toList();
    }

    private static void requireBetweenOneAnd(int maximum, int value, String what) {
        if (value < 1 || value > maximum) {
            throw new InvalidAchievementRuleException(String.format("%s must be between 1 and %d", what, maximum));
        }
    }
}
