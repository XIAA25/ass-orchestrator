package com.ass.repositories;

import com.ass.domain.dinner.DinnerOption;
import com.ass.domain.dinner.DinnerOptionBuilder;
import com.ass.domain.dinner.DinnerPoll;
import com.ass.domain.dinner.DinnerResponse;
import com.ass.domain.dinner.FirstDinnerVote;
import com.ass.domain.dinner.FirstDinnerVoteBuilder;
import com.ass.entities.DinnerOptionEntity;
import com.ass.entities.DinnerPollEntity;
import com.ass.entities.DinnerResponseEntity;
import com.ass.entities.RestaurantEntity;
import com.ass.entitymappers.DinnerPollEntityMapper;
import com.ass.entitymappers.DinnerResponseEntityMapper;
import com.ass.entitymappers.RestaurantEntityMapper;
import com.ass.genericrepositories.DinnerCoreRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class DinnerRepositoryImpl implements DinnerCoreRepository {

    // Arbitrary but fixed, and different from the queues' key (QueueEntryRepositoryImpl): they never wait for each
    // other.
    static final long DINNER_LOCK_KEY = 7_301_002L;

    @Autowired
    private DinnerPollRepository dinnerPollRepository;

    @Autowired
    private DinnerOptionRepository dinnerOptionRepository;

    @Autowired
    private DinnerResponseRepository dinnerResponseRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private DinnerPollEntityMapper dinnerPollEntityMapper;

    @Autowired
    private DinnerResponseEntityMapper dinnerResponseEntityMapper;

    @Autowired
    private RestaurantEntityMapper restaurantEntityMapper;

    @Override
    public void lockDinner() {
        dinnerPollRepository.lockWithAdvisoryLock(DINNER_LOCK_KEY);
    }

    @Override
    public Optional<DinnerPoll> findLatestPoll() {
        return dinnerPollRepository.findLatest().map(dinnerPollEntityMapper::toDomain);
    }

    @Override
    public DinnerPoll savePoll(DinnerPoll dinnerPoll) {
        DinnerPollEntity dinnerPollEntity = dinnerPoll.id() == null
                ? new DinnerPollEntity()
                : dinnerPollRepository
                        .findById(dinnerPoll.id())
                        .orElseThrow(() -> new IllegalStateException("Dinner poll " + dinnerPoll.id() + " is gone"));
        dinnerPollEntityMapper.copyToEntity(dinnerPoll, dinnerPollEntity);
        return dinnerPollEntityMapper.toDomain(dinnerPollRepository.save(dinnerPollEntity));
    }

    @Override
    public List<FirstDinnerVote> findFirstVotes(Collection<Long> userIds) {
        return dinnerPollRepository.findAllByFirstVoterIdIn(userIds).stream()
                .map(dinnerPollEntity -> FirstDinnerVoteBuilder.builder()
                        .userId(dinnerPollEntity.getFirstVoterId())
                        .votedAt(dinnerPollEntity.getFirstVotedAt())
                        .build())
                .toList();
    }

    @Override
    public void createOptions(long pollId, Collection<Long> restaurantIds) {
        dinnerOptionRepository.saveAll(restaurantIds.stream()
                .map(restaurantId -> DinnerOptionEntity.builder()
                        .pollId(pollId)
                        .restaurantId(restaurantId)
                        .shortlisted(false)
                        .build())
                .toList());
    }

    @Override
    public List<DinnerOption> findOptions(long pollId) {
        List<DinnerOptionEntity> options = dinnerOptionRepository.findAllByPollId(pollId);
        Map<Long, RestaurantEntity> restaurants =
                restaurantRepository
                        .findAllById(options.stream()
                                .map(DinnerOptionEntity::getRestaurantId)
                                .toList())
                        .stream()
                        .collect(Collectors.toMap(RestaurantEntity::getId, Function.identity()));
        return options.stream()
                .map(option -> DinnerOptionBuilder.builder()
                        .restaurant(restaurantEntityMapper.toDomain(restaurants.get(option.getRestaurantId())))
                        .shortlisted(option.isShortlisted())
                        .build())
                .toList();
    }

    @Override
    public void shortlist(long pollId, Collection<Long> restaurantIds) {
        List<DinnerOptionEntity> shortlisted = dinnerOptionRepository.findAllByPollId(pollId).stream()
                .filter(option -> restaurantIds.contains(option.getRestaurantId()))
                .toList();
        shortlisted.forEach(option -> option.setShortlisted(true));
        dinnerOptionRepository.saveAll(shortlisted);
    }

    @Override
    public List<DinnerResponse> findResponses(long pollId) {
        return dinnerResponseRepository.findAllByPollId(pollId).stream()
                .map(dinnerResponseEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<DinnerResponse> findResponse(long pollId, long userId) {
        return dinnerResponseRepository.findByPollIdAndUserId(pollId, userId).map(dinnerResponseEntityMapper::toDomain);
    }

    @Override
    public void saveResponse(long pollId, DinnerResponse dinnerResponse) {
        DinnerResponseEntity dinnerResponseEntity = dinnerResponseRepository
                .findByPollIdAndUserId(pollId, dinnerResponse.userId())
                .orElseGet(() -> DinnerResponseEntity.builder()
                        .pollId(pollId)
                        .userId(dinnerResponse.userId())
                        .build());
        dinnerResponseEntityMapper.copyToEntity(dinnerResponse, dinnerResponseEntity);
        dinnerResponseRepository.save(dinnerResponseEntity);
    }
}
