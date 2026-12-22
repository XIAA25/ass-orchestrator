package com.ass.discord;

import com.ass.domain.events.TurnOffered;
import com.ass.genericrepositories.DiscordMessenger;
import com.ass.services.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Tells players who left their Discord user id that it is their turn. Runs after the offer is committed, so no
 * message announces a turn that was rolled back, and in the background, so Discord never holds the queue lock or
 * slows a player's action. A failure loses the message (the board still shows the turn); nothing is retried.
 */
@Component
public class TurnOfferedListener {

    @Autowired
    private DiscordMessenger discordMessenger;

    @Autowired
    private UserService userService;

    // Named: the scheduler of the queue module is a task executor too.
    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTurnOffered(TurnOffered turnOffered) {
        if (!discordMessenger.isAvailable()) {
            return;
        }
        userService
                .findDiscordUserId(turnOffered.userId())
                .ifPresent(discordUserId -> discordMessenger.sendDirectMessage(discordUserId, message(turnOffered)));
    }

    static String message(TurnOffered turnOffered) {
        return String.format(
                "It's your turn on %s! You have %s to accept.",
                turnOffered.activityName(), inWords(turnOffered.secondsToAccept()));
    }

    // Whole minutes read as minutes, anything else as seconds: "2 minutes", "90 seconds".
    private static String inWords(long seconds) {
        if (seconds % 60 != 0) {
            return seconds + " seconds";
        }
        long minutes = seconds / 60;
        return minutes == 1 ? "1 minute" : minutes + " minutes";
    }
}
