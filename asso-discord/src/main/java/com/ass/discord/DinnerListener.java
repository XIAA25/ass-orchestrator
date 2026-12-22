package com.ass.discord;

import com.ass.domain.dinner.DinnerResult;
import com.ass.domain.events.DinnerOrderingOpened;
import com.ass.domain.events.DinnerVotingStarted;
import com.ass.genericrepositories.DiscordMessenger;
import com.ass.services.UserService;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells players who left their Discord user id that they can vote for, or order, dinner. As for turns
 * ({@link TurnOfferedListener}): after the commit, in the background, and a message that fails is lost.
 */
@Component
public class DinnerListener {

    @Autowired
    private DiscordMessenger discordMessenger;

    @Autowired
    private UserService userService;

    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onVotingStarted(DinnerVotingStarted dinnerVotingStarted) {
        if (discordMessenger.isAvailable()) {
            sendToAll(
                    userService.findDiscordUserIdsSeenSince(dinnerVotingStarted.seenSince()),
                    votingMessage(dinnerVotingStarted));
        }
    }

    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onOrderingOpened(DinnerOrderingOpened dinnerOrderingOpened) {
        if (discordMessenger.isAvailable()) {
            sendToAll(
                    userService.findDiscordUserIds(dinnerOrderingOpened.userIds()),
                    orderingMessage(dinnerOrderingOpened));
        }
    }

    private void sendToAll(List<String> discordUserIds, String message) {
        discordUserIds.forEach(discordUserId -> discordMessenger.sendDirectMessage(discordUserId, message));
    }

    static String votingMessage(DinnerVotingStarted dinnerVotingStarted) {
        return String.format(
                "Dinner time! Vote for a restaurant. You have %s.",
                MessageTimes.inWholeMinutes(dinnerVotingStarted.secondsToVote()));
    }

    static String orderingMessage(DinnerOrderingOpened dinnerOrderingOpened) {
        String shortlist = dinnerOrderingOpened.results().stream()
                .filter(DinnerResult::shortlisted)
                .map(result -> result.restaurant().name())
                .collect(Collectors.joining(" or "));
        String points = dinnerOrderingOpened.results().stream()
                .map(result -> result.restaurant().name() + " " + result.points())
                .collect(Collectors.joining(", "));
        return String.format(
                "Dinner: you can order from %s. You have %s.\nPoints: %s",
                shortlist, MessageTimes.inWholeMinutes(dinnerOrderingOpened.secondsToOrder()), points);
    }
}
