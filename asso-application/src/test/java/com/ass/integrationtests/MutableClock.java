package com.ass.integrationtests;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

/** A clock that stands still until a test moves it, so timers and deadlines can be tested without waiting. */
public class MutableClock extends Clock {

    private volatile Instant instant = currentMillis();

    public void advance(Duration duration) {
        instant = instant.plus(duration);
    }

    /** Back to the real time, truncated to milliseconds so values survive a round trip through PostgreSQL. */
    public void reset() {
        instant = currentMillis();
    }

    @Override
    public Instant instant() {
        return instant;
    }

    @Override
    public ZoneId getZone() {
        return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
        return this;
    }

    private static Instant currentMillis() {
        return Instant.now().truncatedTo(ChronoUnit.MILLIS);
    }
}
