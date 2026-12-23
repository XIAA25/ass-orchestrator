package com.ass.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.domain.leaderboard.LeaderboardScore;
import com.ass.domain.user.User;
import com.ass.domain.user.UserBuilder;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class LeaderboardRankerTest {

    private static final Instant EARLY = Instant.parse("2026-12-23T20:00:00Z");
    private static final Instant LATE = EARLY.plusSeconds(1);

    @Mock
    private UserService userService;

    @InjectMocks
    private LeaderboardRanker leaderboardRanker;

    @Test
    void theHighestComesFirstThenWhoGotThereFirst() {
        when(userService.listUsers()).thenReturn(List.of(user(1, "alice"), user(2, "bob"), user(3, "carol")));

        assertThat(leaderboardRanker.rank(List.of(
                        new LeaderboardScore(1, 5, LATE),
                        new LeaderboardScore(2, 5, EARLY),
                        new LeaderboardScore(3, 6, LATE))))
                .containsExactly(
                        new LeaderboardEntry(1, 3, "carol", 6),
                        new LeaderboardEntry(2, 2, "bob", 5),
                        new LeaderboardEntry(3, 1, "alice", 5));
    }

    @Test
    void onlyTheSameMomentSharesARankAndTheNextOneSkips() {
        when(userService.listUsers())
                .thenReturn(List.of(user(1, "alice"), user(2, "Bob"), user(3, "carol"), user(4, "dave")));

        assertThat(leaderboardRanker.rank(List.of(
                        new LeaderboardScore(3, 5, EARLY),
                        new LeaderboardScore(2, 5, EARLY),
                        new LeaderboardScore(1, 5, EARLY),
                        new LeaderboardScore(4, 5, LATE))))
                .containsExactly(
                        new LeaderboardEntry(1, 1, "alice", 5),
                        new LeaderboardEntry(1, 2, "Bob", 5),
                        new LeaderboardEntry(1, 3, "carol", 5),
                        new LeaderboardEntry(4, 4, "dave", 5));
    }

    @Test
    void whoIsBannedOrDoesNotTakePartTakesNoPlace() {
        when(userService.listUsers())
                .thenReturn(List.of(
                        UserBuilder.builder(user(1, "alice")).bannedAt(EARLY).build(),
                        UserBuilder.builder(user(2, "bob")).metaGameOptIn(false).build(),
                        user(3, "carol")));

        assertThat(leaderboardRanker.rank(List.of(
                        new LeaderboardScore(1, 9, EARLY),
                        new LeaderboardScore(2, 8, EARLY),
                        new LeaderboardScore(3, 1, EARLY))))
                .containsExactly(new LeaderboardEntry(1, 3, "carol", 1));
    }

    private static User user(long id, String username) {
        return UserBuilder.builder()
                .id(id)
                .username(username)
                .metaGameOptIn(true)
                .build();
    }
}
