package com.ass.dinner;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Ends each phase when its time is up. The deadlines are stored, so a restart loses nothing. Integration tests switch
 * it off and call the service themselves.
 */
@Component
@ConditionalOnProperty(name = "ass.dinner.deadlines.enabled", havingValue = "true", matchIfMissing = true)
public class DinnerDeadlineScheduler {

    @Autowired
    private DinnerService dinnerService;

    @Scheduled(fixedDelay = 1000)
    public void endPhaseWhenDue() {
        dinnerService.endPhaseWhenDue();
    }
}
