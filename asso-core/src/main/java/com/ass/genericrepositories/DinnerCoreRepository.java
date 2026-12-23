package com.ass.genericrepositories;

import com.ass.domain.dinner.DinnerOption;
import com.ass.domain.dinner.DinnerPoll;
import com.ass.domain.dinner.DinnerResponse;
import com.ass.domain.dinner.FirstDinnerVote;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DinnerCoreRepository {

    /**
     * Makes this transaction the only one changing anything about dinner until it ends. Must be the first database
     * call of every change.
     */
    void lockDinner();

    Optional<DinnerPoll> findLatestPoll();

    /** Inserts a new poll (null id) or updates an existing one. */
    DinnerPoll savePoll(DinnerPoll dinnerPoll);

    /** Every poll in which one of these users voted first. */
    List<FirstDinnerVote> findFirstVotes(Collection<Long> userIds);

    void createOptions(long pollId, Collection<Long> restaurantIds);

    List<DinnerOption> findOptions(long pollId);

    void shortlist(long pollId, Collection<Long> restaurantIds);

    List<DinnerResponse> findResponses(long pollId);

    Optional<DinnerResponse> findResponse(long pollId, long userId);

    /** Inserts or replaces the user's response. */
    void saveResponse(long pollId, DinnerResponse dinnerResponse);
}
