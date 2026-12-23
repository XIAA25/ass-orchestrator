package com.ass.achievements;

import com.ass.achievements.AchievementCalculator.Totals;
import com.ass.domain.achievement.AchievementUnlock;
import com.ass.domain.achievement.Prestige;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.user.User;
import com.ass.exceptions.MetaGameOffException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.facades.QueueFacade;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import com.ass.genericrepositories.PrestigeCoreRepository;
import com.ass.services.UserService;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reads where players are: from their recorded plays, their prestiges and what they unlocked. */
@Service
public class PlayerStandingService {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private PrestigeCoreRepository prestigeCoreRepository;

    @Autowired
    private AchievementUnlockCoreRepository achievementUnlockCoreRepository;

    @Autowired
    private UserService userService;

    /** The user, when they take part in the meta-game; else throws {@link MetaGameOffException}. */
    public User requireParticipant(long userId) {
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!user.metaGameOptIn()) {
            throw new MetaGameOffException();
        }
        return user;
    }

    /** One for every player asked for, by user id. */
    @Transactional(readOnly = true)
    public Map<Long, PlayerStanding> findStandings(Collection<Long> userIds) {
        Map<Long, List<Prestige>> prestigesByUser =
                prestigeCoreRepository.findByUserIds(userIds).stream().collect(Collectors.groupingBy(Prestige::userId));
        Map<Long, List<CycleTotals>> playsByUser =
                queueFacade.sumCycles(userIds).stream().collect(Collectors.groupingBy(CycleTotals::userId));
        Map<Long, List<AchievementUnlock>> unlocksByUser =
                achievementUnlockCoreRepository.findByUserIds(userIds).stream()
                        .collect(Collectors.groupingBy(AchievementUnlock::userId));
        Map<Long, PlayerStanding> standings = new HashMap<>();
        for (Long userId : userIds) {
            standings.put(
                    userId,
                    standing(
                            userId,
                            prestigesByUser.getOrDefault(userId, List.of()),
                            playsByUser.getOrDefault(userId, List.of()),
                            unlocksByUser.getOrDefault(userId, List.of())));
        }
        return standings;
    }

    private PlayerStanding standing(
            long userId, List<Prestige> prestiges, List<CycleTotals> plays, List<AchievementUnlock> unlocks) {
        int timesPrestiged = prestiges.size();
        Totals allTime = new Totals(plays, timesPrestiged);
        // One more query for each player who ever prestiged: a handful of people in one arcade.
        Totals thisRun = prestiges.isEmpty()
                ? allTime
                : new Totals(
                        queueFacade.sumCyclesAfter(userId, prestiges.getLast().prestigedAt()), timesPrestiged);
        List<AchievementUnlock> current = unlocks.stream()
                .filter(unlock -> unlock.run() == null || unlock.run() == timesPrestiged)
                .toList();
        return new PlayerStanding(timesPrestiged, allTime, thisRun, current);
    }
}
