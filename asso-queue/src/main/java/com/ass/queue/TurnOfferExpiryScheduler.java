package com.ass.queue;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Treats expired turn offers as skips. Integration tests switch it off and trigger expiry themselves, so
 * the background task never races with a test's assertions.
 */
@Component
@ConditionalOnProperty(name = "ass.queue.turn-offer-expiry.enabled", havingValue = "true", matchIfMissing = true)
public class TurnOfferExpiryScheduler {

    @Autowired
    private QueueService queueService;

    // Scans every second. The deadline itself is stored on each offer (2 minutes by default), so the scan
    // only needs to be frequent enough for an expired offer to move on promptly. A scan that finds nothing
    // costs one small query: the queue table only ever holds the players currently in line.
    @Scheduled(fixedDelay = 1000)
    public void expireTurnOffers() {
        boolean expired = true;
        while (expired) {
            expired = queueService.expireNextTurnOffer();
        }
    }
}
