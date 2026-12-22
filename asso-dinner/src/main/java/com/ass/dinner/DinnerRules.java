package com.ass.dinner;

import com.ass.domain.dinner.DinnerResponse;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

/** The poll's arithmetic, without a database. */
final class DinnerRules {

    static final int MAX_CHOICES = 3;
    static final int SHORTLIST_SIZE = 2;

    private DinnerRules() {}

    /** Points per restaurant: 3 for a first choice, 2 for a second, 1 for a third. Without votes: not in the map. */
    static Map<Long, Integer> points(Collection<DinnerResponse> responses) {
        Map<Long, Integer> points = new HashMap<>();
        for (DinnerResponse response : responses) {
            List<Long> choiceIds = response.choiceIds();
            for (int index = 0; index < choiceIds.size(); index++) {
                points.merge(choiceIds.get(index), MAX_CHOICES - index, Integer::sum);
            }
        }
        return points;
    }

    /** The (at most) two restaurants with the most points; chance decides between equals. */
    static List<Long> shortlist(Map<Long, Integer> points, RandomGenerator randomGenerator) {
        List<Long> restaurantIds = new ArrayList<>(points.keySet());
        // The sort is stable: shuffling first leaves equals in random order.
        Collections.shuffle(restaurantIds, randomGenerator);
        restaurantIds.sort(Comparator.comparing(points::get, Comparator.reverseOrder()));
        return restaurantIds.stream().limit(SHORTLIST_SIZE).toList();
    }
}
