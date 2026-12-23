package com.ass.achievements;

import com.ass.domain.events.CyclesCompleted;
import com.ass.domain.events.FirstDinnerVoteCast;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Checks achievements when something happened. After the play or vote is saved and in the background, so it never slows
 * down or breaks the queue or the dinner. A check that fails is logged and loses nothing: the player's next check, or the
 * next start, finds the same plays and votes.
 */
@Component
public class AchievementCheckListener {

    @Autowired
    private AchievementCheckService achievementCheckService;

    // Named: the schedulers of the queue and dinner modules are task executors too.
    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onCyclesCompleted(CyclesCompleted cyclesCompleted) {
        achievementCheckService.checkPlayers(cyclesCompleted.userIds());
    }

    @Async("applicationTaskExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onFirstDinnerVoteCast(FirstDinnerVoteCast firstDinnerVoteCast) {
        achievementCheckService.checkPlayers(List.of(firstDinnerVoteCast.userId()));
    }

    // In the background too: an error here would otherwise stop the whole application from starting.
    @Async("applicationTaskExecutor")
    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        achievementCheckService.checkEveryone();
    }
}
