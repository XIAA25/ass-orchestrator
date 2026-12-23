package com.ass.services;

import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.domain.leaderboard.LeaderboardEntryBuilder;
import com.ass.domain.leaderboard.LeaderboardScore;
import com.ass.domain.user.User;
import com.ass.exceptions.UserNotFoundException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/** The rules every leaderboard shares, whatever it counts (achievements spec, A-D5). */
@Service
public class LeaderboardRanker {

    @Autowired
    private UserService userService;

    /** Highest score first, then who reached it first. Leaves out players who can't be on a leaderboard. */
    public List<LeaderboardEntry> rank(List<LeaderboardScore> scores) {
        Map<Long, User> players = userService.listUsers().stream()
                .filter(LeaderboardRanker::isVisible)
                .collect(Collectors.toMap(User::id, Function.identity()));
        List<LeaderboardScore> sorted = scores.stream()
                .filter(score -> players.containsKey(score.userId()))
                .sorted(Comparator.comparingInt(LeaderboardScore::score)
                        .reversed()
                        .thenComparing(LeaderboardScore::reachedAt)
                        .thenComparing(score -> players.get(score.userId()).username(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        List<LeaderboardEntry> entries = new ArrayList<>();
        for (int index = 0; index < sorted.size(); index++) {
            LeaderboardScore score = sorted.get(index);
            boolean shared = index > 0 && isEqual(score, sorted.get(index - 1));
            entries.add(LeaderboardEntryBuilder.builder()
                    .rank(shared ? entries.getLast().rank() : index + 1)
                    .userId(score.userId())
                    .username(players.get(score.userId()).username())
                    .score(score.score())
                    .build());
        }
        return entries;
    }

    /** A player others may look at. Throws {@link UserNotFoundException} for one who can't be on a leaderboard. */
    public User requireVisiblePlayer(long userId) {
        return userService
                .findById(userId)
                .filter(LeaderboardRanker::isVisible)
                .orElseThrow(() -> new UserNotFoundException(userId));
    }

    private static boolean isVisible(User user) {
        return user.metaGameOptIn() && !user.isBanned();
    }

    private static boolean isEqual(LeaderboardScore one, LeaderboardScore other) {
        return one.score() == other.score() && one.reachedAt().equals(other.reachedAt());
    }
}
