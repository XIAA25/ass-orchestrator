package com.ass.dinner;

import com.ass.domain.dinner.DinnerOption;
import com.ass.domain.dinner.DinnerParticipant;
import com.ass.domain.dinner.DinnerParticipantBuilder;
import com.ass.domain.dinner.DinnerPhase;
import com.ass.domain.dinner.DinnerPoll;
import com.ass.domain.dinner.DinnerPollBuilder;
import com.ass.domain.dinner.DinnerResponse;
import com.ass.domain.dinner.DinnerResponseBuilder;
import com.ass.domain.dinner.DinnerResult;
import com.ass.domain.dinner.DinnerResultBuilder;
import com.ass.domain.dinner.DinnerSettings;
import com.ass.domain.dinner.DinnerView;
import com.ass.domain.dinner.DinnerViewBuilder;
import com.ass.domain.dinner.FirstDinnerVote;
import com.ass.domain.dinner.Restaurant;
import com.ass.domain.events.DinnerOrderingOpenedBuilder;
import com.ass.domain.events.DinnerVotingStartedBuilder;
import com.ass.domain.events.FirstDinnerVoteCastBuilder;
import com.ass.domain.user.User;
import com.ass.exceptions.DinnerActionNotAllowedException;
import com.ass.exceptions.InvalidDinnerInputException;
import com.ass.genericrepositories.DinnerCoreRepository;
import com.ass.genericrepositories.DinnerSettingsCoreRepository;
import com.ass.genericrepositories.RestaurantCoreRepository;
import com.ass.services.UserService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The dinner poll's state machine: voting, ordering, closed. Every change takes the dinner lock first, so a vote never
 * lands in a phase that is just ending and a phase ends once.
 */
@Service
public class DinnerService {

    static final int ORDER_TEXT_MAX_LENGTH = 500;

    // Whoever had the page open this recently is told that voting started. Friends who are not there are left alone.
    private static final Duration AROUND = Duration.ofMinutes(30);

    @Autowired
    private DinnerCoreRepository dinnerCoreRepository;

    @Autowired
    private RestaurantCoreRepository restaurantCoreRepository;

    @Autowired
    private DinnerSettingsCoreRepository dinnerSettingsCoreRepository;

    @Autowired
    private UserService userService;

    @Autowired
    private ApplicationEventPublisher applicationEventPublisher;

    @Autowired
    private Clock clock;

    @Transactional(readOnly = true)
    public DinnerView getDinner(boolean includeHidden) {
        Instant now = clock.instant();
        Optional<DinnerPoll> poll =
                dinnerCoreRepository.findLatestPoll().filter(latest -> includeHidden || !latest.hidden());
        if (poll.isEmpty()) {
            return DinnerViewBuilder.builder()
                    .now(now)
                    .results(List.of())
                    .participants(List.of())
                    .build();
        }
        long pollId = poll.get().id();
        List<DinnerParticipant> participants = participants(pollId);
        return DinnerViewBuilder.builder()
                .now(now)
                .poll(poll.get())
                .results(results(pollId, participants))
                .participants(participants)
                .build();
    }

    @Transactional
    public void vote(long userId, List<Long> restaurantIds) {
        DinnerPoll poll = lockOpenPoll();
        if (poll.phase() != DinnerPhase.VOTING) {
            throw new DinnerActionNotAllowedException("Voting is closed");
        }
        if (restaurantIds.isEmpty() || restaurantIds.size() > DinnerRules.MAX_CHOICES) {
            throw new InvalidDinnerInputException("Choose one to three restaurants");
        }
        if (new HashSet<>(restaurantIds).size() < restaurantIds.size()) {
            throw new InvalidDinnerInputException("Choose each restaurant only once");
        }
        List<Long> optionIds = dinnerCoreRepository.findOptions(poll.id()).stream()
                .map(option -> option.restaurant().id())
                .toList();
        if (!optionIds.containsAll(restaurantIds)) {
            throw new InvalidDinnerInputException("That restaurant is not part of this poll");
        }
        dinnerCoreRepository.saveResponse(
                poll.id(),
                DinnerResponseBuilder.builder()
                        .userId(userId)
                        .choiceIds(restaurantIds)
                        .build());
        // Under the dinner lock, so of two votes at the same moment one is first.
        if (poll.firstVoterId() == null) {
            dinnerCoreRepository.savePoll(DinnerPollBuilder.builder(poll)
                    .firstVoterId(userId)
                    .firstVotedAt(clock.instant())
                    .build());
            applicationEventPublisher.publishEvent(
                    FirstDinnerVoteCastBuilder.builder().userId(userId).build());
        }
    }

    @Transactional(readOnly = true)
    public List<FirstDinnerVote> findFirstVotes(Collection<Long> userIds) {
        return dinnerCoreRepository.findFirstVotes(userIds);
    }

    @Transactional
    public void order(long userId, long restaurantId, String text) {
        DinnerPoll poll = lockOpenPoll();
        if (poll.phase() != DinnerPhase.ORDERING) {
            throw new DinnerActionNotAllowedException("Ordering has not started yet");
        }
        boolean shortlisted = dinnerCoreRepository.findOptions(poll.id()).stream()
                .anyMatch(option -> option.shortlisted() && option.restaurant().id() == restaurantId);
        if (!shortlisted) {
            throw new InvalidDinnerInputException("You can only order from a shortlisted restaurant");
        }
        String trimmed = text.trim();
        if (trimmed.isEmpty() || trimmed.length() > ORDER_TEXT_MAX_LENGTH) {
            throw new InvalidDinnerInputException(
                    String.format("Your order must be 1 to %d characters", ORDER_TEXT_MAX_LENGTH));
        }
        dinnerCoreRepository.saveResponse(
                poll.id(),
                DinnerResponseBuilder.builder(responseOf(poll.id(), userId))
                        .optedOut(false)
                        .orderRestaurantId(restaurantId)
                        .orderText(trimmed)
                        .build());
    }

    @Transactional
    public void optOut(long userId) {
        DinnerPoll poll = lockOpenPoll();
        // Once voting has ended the vote stays: it is part of the result.
        List<Long> choiceIds = poll.phase() == DinnerPhase.VOTING
                ? List.of()
                : responseOf(poll.id(), userId).choiceIds();
        dinnerCoreRepository.saveResponse(
                poll.id(),
                DinnerResponseBuilder.builder()
                        .userId(userId)
                        .choiceIds(choiceIds)
                        .optedOut(true)
                        .build());
    }

    @Transactional
    public void startPoll() {
        dinnerCoreRepository.lockDinner();
        if (dinnerCoreRepository
                .findLatestPoll()
                .filter(latest -> latest.phase() != DinnerPhase.CLOSED)
                .isPresent()) {
            throw new DinnerActionNotAllowedException("A dinner poll is already running");
        }
        List<Long> restaurantIds = restaurantCoreRepository.findAll().stream()
                .filter(Restaurant::enabled)
                .map(Restaurant::id)
                .toList();
        if (restaurantIds.isEmpty()) {
            throw new DinnerActionNotAllowedException("Add a restaurant first");
        }
        DinnerSettings settings = dinnerSettingsCoreRepository.find();
        Instant now = clock.instant();
        Instant votingEndsAt = now.plus(Duration.ofMinutes(settings.votingMinutes()));
        DinnerPoll poll = dinnerCoreRepository.savePoll(DinnerPollBuilder.builder()
                .phase(DinnerPhase.VOTING)
                .votingEndsAt(votingEndsAt)
                .orderingEndsAt(votingEndsAt.plus(Duration.ofMinutes(settings.orderingMinutes())))
                .build());
        dinnerCoreRepository.createOptions(poll.id(), restaurantIds);
        applicationEventPublisher.publishEvent(DinnerVotingStartedBuilder.builder()
                .seenSince(now.minus(AROUND))
                .secondsToVote(Duration.between(now, votingEndsAt).toSeconds())
                .build());
    }

    @Transactional
    public void closeVoting() {
        endVoting(lockPollIn(DinnerPhase.VOTING, "Voting is already closed"));
    }

    @Transactional
    public void closeOrdering() {
        endOrdering(lockPollIn(DinnerPhase.ORDERING, "Ordering is not open"));
    }

    @Transactional
    public void setHidden(boolean hidden) {
        dinnerCoreRepository.lockDinner();
        DinnerPoll poll = dinnerCoreRepository
                .findLatestPoll()
                .orElseThrow(() -> new DinnerActionNotAllowedException("There is no dinner poll"));
        dinnerCoreRepository.savePoll(
                DinnerPollBuilder.builder(poll).hidden(hidden).build());
    }

    /** Ends the current phase if its time is up. Does nothing without a running poll. */
    @Transactional
    public void endPhaseWhenDue() {
        dinnerCoreRepository.lockDinner();
        Optional<DinnerPoll> latest = dinnerCoreRepository.findLatestPoll();
        if (latest.isEmpty()) {
            return;
        }
        DinnerPoll poll = latest.get();
        Instant now = clock.instant();
        if (poll.phase() == DinnerPhase.VOTING && !now.isBefore(poll.votingEndsAt())) {
            endVoting(poll);
        } else if (poll.phase() == DinnerPhase.ORDERING && !now.isBefore(poll.orderingEndsAt())) {
            endOrdering(poll);
        }
    }

    private void endVoting(DinnerPoll poll) {
        Instant now = clock.instant();
        // Ended early, ordering gets its full time from now. Ended late (the server was down), the deadlines stand.
        Instant votingEndedAt = now.isBefore(poll.votingEndsAt()) ? now : poll.votingEndsAt();
        Instant orderingEndsAt = votingEndedAt.plus(Duration.between(poll.votingEndsAt(), poll.orderingEndsAt()));
        List<DinnerParticipant> participants = participants(poll.id());
        Map<Long, Integer> points = DinnerRules.points(responsesOf(participants));
        dinnerCoreRepository.shortlist(poll.id(), DinnerRules.shortlist(points, ThreadLocalRandom.current()));

        // Without votes there is nothing to order from; after a long outage dinner is over.
        boolean ordering = !points.isEmpty() && now.isBefore(orderingEndsAt);
        dinnerCoreRepository.savePoll(DinnerPollBuilder.builder(poll)
                .phase(ordering ? DinnerPhase.ORDERING : DinnerPhase.CLOSED)
                .votingEndsAt(votingEndedAt)
                .orderingEndsAt(ordering ? orderingEndsAt : votingEndedAt)
                .build());
        if (ordering && !poll.hidden()) {
            applicationEventPublisher.publishEvent(DinnerOrderingOpenedBuilder.builder()
                    .userIds(responsesOf(participants).stream()
                            .filter(response -> !response.choiceIds().isEmpty())
                            .map(DinnerResponse::userId)
                            .toList())
                    .results(results(poll.id(), participants).stream()
                            .filter(result -> result.points() > 0)
                            .toList())
                    .secondsToOrder(Duration.between(now, orderingEndsAt).toSeconds())
                    .build());
        }
    }

    private void endOrdering(DinnerPoll poll) {
        Instant now = clock.instant();
        dinnerCoreRepository.savePoll(DinnerPollBuilder.builder(poll)
                .phase(DinnerPhase.CLOSED)
                .orderingEndsAt(now.isBefore(poll.orderingEndsAt()) ? now : poll.orderingEndsAt())
                .build());
    }

    /** The poll people can answer now. */
    private DinnerPoll lockOpenPoll() {
        dinnerCoreRepository.lockDinner();
        return dinnerCoreRepository
                .findLatestPoll()
                .filter(latest -> latest.phase() != DinnerPhase.CLOSED && !latest.hidden())
                .orElseThrow(() -> new DinnerActionNotAllowedException("The dinner poll is closed"));
    }

    private DinnerPoll lockPollIn(DinnerPhase phase, String otherwise) {
        dinnerCoreRepository.lockDinner();
        return dinnerCoreRepository
                .findLatestPoll()
                .filter(latest -> latest.phase() == phase)
                .orElseThrow(() -> new DinnerActionNotAllowedException(otherwise));
    }

    private DinnerResponse responseOf(long pollId, long userId) {
        return dinnerCoreRepository
                .findResponse(pollId, userId)
                .orElseGet(() -> DinnerResponseBuilder.builder()
                        .userId(userId)
                        .choiceIds(List.of())
                        .build());
    }

    /** Everyone who answered, by name. Someone banned since then no longer counts. */
    private List<DinnerParticipant> participants(long pollId) {
        List<DinnerResponse> responses = dinnerCoreRepository.findResponses(pollId);
        Map<Long, User> users =
                userService
                        .findAllByIds(
                                responses.stream().map(DinnerResponse::userId).toList())
                        .stream()
                        .collect(Collectors.toMap(User::id, Function.identity()));
        return responses.stream()
                .filter(response -> !users.get(response.userId()).isBanned())
                .map(response -> DinnerParticipantBuilder.builder()
                        .username(users.get(response.userId()).username())
                        .response(response)
                        .build())
                .sorted(Comparator.comparing(DinnerParticipant::username, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static List<DinnerResponse> responsesOf(Collection<DinnerParticipant> participants) {
        return participants.stream().map(DinnerParticipant::response).toList();
    }

    /** Shortlisted first (chance may have decided between equals), then by points, then by name. */
    private List<DinnerResult> results(long pollId, Collection<DinnerParticipant> participants) {
        Map<Long, Integer> points = DinnerRules.points(responsesOf(participants));
        List<DinnerOption> options = dinnerCoreRepository.findOptions(pollId);
        return options.stream()
                .map(option -> DinnerResultBuilder.builder()
                        .restaurant(option.restaurant())
                        .shortlisted(option.shortlisted())
                        .points(points.getOrDefault(option.restaurant().id(), 0))
                        .build())
                .sorted(Comparator.comparing(DinnerResult::shortlisted, Comparator.reverseOrder())
                        .thenComparing(DinnerResult::points, Comparator.reverseOrder())
                        .thenComparing(result -> result.restaurant().name(), String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}
