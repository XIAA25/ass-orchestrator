package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementPreview;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.domain.achievement.AchievementRuleOverviewBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.exceptions.AchievementAlreadyUnlockedException;
import com.ass.exceptions.AchievementRuleNotFoundException;
import com.ass.exceptions.InvalidAchievementRuleException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import com.ass.genericrepositories.MetaGameCoreRepository;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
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
    private AchievementUnlockCoreRepository achievementUnlockCoreRepository;

    @Autowired
    private MetaGameCoreRepository metaGameCoreRepository;

    @Autowired
    private AchievementCheckService achievementCheckService;

    @Autowired
    private QueueFacade queueFacade;

    @Transactional(readOnly = true)
    public List<AchievementRuleOverview> listRules() {
        Set<Long> unlockedLevelIds = achievementUnlockCoreRepository.findUnlockedLevelIds();
        return achievementRuleCoreRepository.findAll().stream()
                .map(achievementRule -> overview(achievementRule, unlockedLevelIds))
                .toList();
    }

    /** Creates (null id) or updates a rule, and unlocks it for everyone who already reached it. */
    @Transactional
    public AchievementRuleOverview saveRule(AchievementRule achievementRule) {
        metaGameCoreRepository.lockMetaGame();
        AchievementRule saved = achievementRuleCoreRepository.save(validRule(achievementRule));
        achievementCheckService.checkRule(saved);
        return overview(saved, achievementUnlockCoreRepository.findUnlockedLevelIds());
    }

    @Transactional(readOnly = true)
    public AchievementPreview previewRule(AchievementRule achievementRule) {
        return achievementCheckService.preview(validRule(achievementRule));
    }

    private static AchievementRuleOverview overview(AchievementRule achievementRule, Set<Long> unlockedLevelIds) {
        return AchievementRuleOverviewBuilder.builder()
                .achievementRule(achievementRule)
                .unlockedThresholds(achievementRule.levels().stream()
                        .filter(level -> unlockedLevelIds.contains(level.id()))
                        .map(AchievementLevel::threshold)
                        .toList())
                .build();
    }

    /** The rule as it can be saved; its levels have the ids they are stored under, if they are. */
    private AchievementRule validRule(AchievementRule achievementRule) {
        requireValidScope(achievementRule);
        if (achievementRule.resetsAfterPrestige()
                && !achievementRule.statistic().isResettable()) {
            throw new InvalidAchievementRuleException("This statistic can't reset after a prestige");
        }
        if (achievementRule.secret() && achievementRule.resetsAfterPrestige()) {
            throw new InvalidAchievementRuleException("Only a permanent achievement can be secret");
        }
        if (achievementRule.statistic() == AchievementStatistic.GIVEN_BY_ADMIN
                && (achievementRule.levels().size() != 1
                        || achievementRule.levels().getFirst().threshold() != 1)) {
            throw new InvalidAchievementRuleException("An achievement you give by hand has one level, which reaches 1");
        }
        AchievementRule valid = AchievementRuleBuilder.builder(achievementRule)
                .name(validName(achievementRule.name()))
                .levels(validLevels(achievementRule.levels()))
                .build();
        if (valid.id() == null) {
            return valid;
        }
        AchievementRule stored = achievementRuleCoreRepository
                .findById(valid.id())
                .orElseThrow(() -> new AchievementRuleNotFoundException(valid.id()));
        requireUnlockedPartsUnchanged(stored, valid);
        Map<Integer, Long> storedLevelIds =
                stored.levels().stream().collect(Collectors.toMap(AchievementLevel::threshold, AchievementLevel::id));
        return AchievementRuleBuilder.builder(valid)
                .levels(valid.levels().stream()
                        .map(level -> AchievementLevelBuilder.builder(level)
                                .id(storedLevelIds.get(level.threshold()))
                                .build())
                        .toList())
                .build();
    }

    // What somebody has must keep meaning what it meant when they unlocked it (A-D7).
    private void requireUnlockedPartsUnchanged(AchievementRule stored, AchievementRule changed) {
        List<Integer> unlockedThresholds = overview(stored, achievementUnlockCoreRepository.findUnlockedLevelIds())
                .unlockedThresholds();
        if (unlockedThresholds.isEmpty()) {
            return;
        }
        if (stored.statistic() != changed.statistic()
                || stored.scope() != changed.scope()
                || !Objects.equals(stored.activityId(), changed.activityId())
                || stored.resetsAfterPrestige() != changed.resetsAfterPrestige()) {
            throw new AchievementAlreadyUnlockedException(
                    "Somebody already has this achievement, so what it counts can't change."
                            + " Switch it off and add a new one instead");
        }
        List<Integer> changedThresholds =
                changed.levels().stream().map(AchievementLevel::threshold).toList();
        for (Integer unlockedThreshold : unlockedThresholds) {
            if (!changedThresholds.contains(unlockedThreshold)) {
                throw new AchievementAlreadyUnlockedException(String.format(
                        "Somebody already unlocked the level that reaches %d, so it has to stay", unlockedThreshold));
            }
        }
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
