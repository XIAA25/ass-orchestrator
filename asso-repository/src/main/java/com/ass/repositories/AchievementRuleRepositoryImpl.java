package com.ass.repositories;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementRule;
import com.ass.entities.AchievementLevelEntity;
import com.ass.entities.AchievementRuleEntity;
import com.ass.entitymappers.AchievementRuleEntityMapper;
import com.ass.exceptions.AchievementRuleNotFoundException;
import com.ass.genericrepositories.AchievementRuleCoreRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class AchievementRuleRepositoryImpl implements AchievementRuleCoreRepository {

    @Autowired
    private AchievementRuleRepository achievementRuleRepository;

    @Autowired
    private AchievementLevelRepository achievementLevelRepository;

    @Autowired
    private AchievementRuleEntityMapper achievementRuleEntityMapper;

    @Override
    public List<AchievementRule> findAll() {
        Map<Long, List<AchievementLevelEntity>> levelsByRule =
                achievementLevelRepository.findAllOrderByThreshold().stream()
                        .collect(Collectors.groupingBy(AchievementLevelEntity::getRuleId));
        return achievementRuleRepository.findAllOrderByName().stream()
                .map(rule ->
                        achievementRuleEntityMapper.toDomain(rule, levelsByRule.getOrDefault(rule.getId(), List.of())))
                .toList();
    }

    @Override
    public Optional<AchievementRule> findById(long id) {
        return achievementRuleRepository
                .findById(id)
                .map(rule ->
                        achievementRuleEntityMapper.toDomain(rule, achievementLevelRepository.findAllByRuleId(id)));
    }

    @Override
    public AchievementRule save(AchievementRule achievementRule) {
        AchievementRuleEntity achievementRuleEntity = achievementRule.id() == null
                ? new AchievementRuleEntity()
                : achievementRuleRepository
                        .findById(achievementRule.id())
                        .orElseThrow(() -> new AchievementRuleNotFoundException(achievementRule.id()));
        achievementRuleEntityMapper.copyToEntity(achievementRule, achievementRuleEntity);
        AchievementRuleEntity saved = achievementRuleRepository.save(achievementRuleEntity);
        return achievementRuleEntityMapper.toDomain(saved, saveLevels(saved.getId(), achievementRule.levels()));
    }

    private List<AchievementLevelEntity> saveLevels(long ruleId, List<AchievementLevel> levels) {
        Map<Integer, AchievementLevelEntity> existing = achievementLevelRepository.findAllByRuleId(ruleId).stream()
                .collect(Collectors.toMap(AchievementLevelEntity::getThreshold, Function.identity()));
        List<AchievementLevelEntity> kept = new ArrayList<>();
        for (AchievementLevel level : levels) {
            AchievementLevelEntity achievementLevelEntity = existing.remove(level.threshold());
            if (achievementLevelEntity == null) {
                achievementLevelEntity = AchievementLevelEntity.builder()
                        .ruleId(ruleId)
                        .threshold(level.threshold())
                        .build();
            }
            achievementLevelEntity.setReward(level.reward());
            kept.add(achievementLevelEntity);
        }
        // What is left in the map is no longer in the rule.
        achievementLevelRepository.deleteAll(existing.values());
        return achievementLevelRepository.saveAll(kept);
    }
}
