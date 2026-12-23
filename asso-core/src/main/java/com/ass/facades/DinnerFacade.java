package com.ass.facades;

import com.ass.domain.dinner.DinnerSettings;
import com.ass.domain.dinner.DinnerView;
import com.ass.domain.dinner.FirstDinnerVote;
import com.ass.domain.dinner.Restaurant;
import java.util.Collection;
import java.util.List;

/** The dinner poll (dinner spec): rank restaurants, then order from the best two. */
public interface DinnerFacade {

    /** The newest poll, whatever its phase. A hidden one only shows with {@code includeHidden}. */
    DinnerView getDinner(boolean includeHidden);

    /** Votes, or replaces the earlier vote: one to three different restaurants, favourite first. */
    void vote(long userId, List<Long> restaurantIds);

    /** Orders from a shortlisted restaurant, or replaces the earlier order. Voting first is not needed. */
    void order(long userId, long restaurantId, String text);

    /** The user wants no food. Voting or ordering afterwards undoes it. */
    void optOut(long userId);

    /** The polls in which these users voted first, whatever they did with that vote afterwards. */
    List<FirstDinnerVote> findFirstVotes(Collection<Long> userIds);

    void startPoll();

    /** Before its time is up. The full ordering time starts now. */
    void closeVoting();

    void closeOrdering();

    void setHidden(boolean hidden);

    /** On or off, sorted by name. */
    List<Restaurant> listRestaurants();

    Restaurant createRestaurant(Restaurant restaurant);

    /** A poll already started keeps its restaurants, on or off. */
    Restaurant updateRestaurant(Restaurant restaurant);

    DinnerSettings getSettings();

    /** Applies from the next poll. */
    DinnerSettings updateSettings(DinnerSettings dinnerSettings);
}
