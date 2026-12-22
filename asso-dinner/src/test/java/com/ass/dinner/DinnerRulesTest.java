package com.ass.dinner;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.dinner.DinnerResponse;
import com.ass.domain.dinner.DinnerResponseBuilder;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DinnerRulesTest {

    @Test
    void aFirstChoiceIsWorthThreePointsASecondTwoAndAThirdOne() {
        assertThat(DinnerRules.points(List.of(vote(1L, 2L, 3L), vote(2L), vote(3L, 2L), vote())))
                .containsExactlyInAnyOrderEntriesOf(Map.of(1L, 3, 2L, 7, 3L, 4));
    }

    @Test
    void theTwoWithTheMostPointsAreShortlistedBestFirst() {
        assertThat(DinnerRules.shortlist(Map.of(1L, 2, 2L, 9, 3L, 5), new Random(1)))
                .containsExactly(2L, 3L);
    }

    @Test
    void fewerThanTwoWithPointsMakeAShorterShortlist() {
        assertThat(DinnerRules.shortlist(Map.of(4L, 3), new Random(1))).containsExactly(4L);
        assertThat(DinnerRules.shortlist(Map.of(), new Random(1))).isEmpty();
    }

    @Test
    void chanceDecidesBetweenEqualsButNeverAgainstMorePoints() {
        Set<List<Long>> shortlists = new HashSet<>();
        for (int seed = 0; seed < 50; seed++) {
            shortlists.add(DinnerRules.shortlist(Map.of(1L, 5, 2L, 3, 3L, 3), new Random(seed)));
        }
        assertThat(shortlists).containsExactlyInAnyOrder(List.of(1L, 2L), List.of(1L, 3L));
    }

    private static DinnerResponse vote(Long... choiceIds) {
        return DinnerResponseBuilder.builder().choiceIds(List.of(choiceIds)).build();
    }
}
