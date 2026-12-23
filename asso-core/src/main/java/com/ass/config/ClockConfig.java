package com.ass.config;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    static final Duration LARGEST_IGNORED_STEP_BACK = Duration.ofSeconds(10);

    // Ticks in microseconds, PostgreSQL's timestamp precision: an instant the backend computes is exactly
    // the one it stores, so a value returned right after a write equals the same value read back later.
    // (With nanoseconds, PostgreSQL rounded them and the same pause time came back different.)
    @Bean
    public Clock clock() {
        return ignoringSmallStepsBack(Clock.tick(Clock.systemUTC(), Duration.of(1, ChronoUnit.MICROS)));
    }

    /**
     * Repeats the latest time while the computer's clock is a little behind it. Computers correct their clock now and then
     * (Docker Desktop's stepped back 1.7 s), and a play would end before it started. A larger step back is followed:
     * after correcting a clock that was an hour ahead, time must not stand still for an hour.
     */
    static Clock ignoringSmallStepsBack(InstantSource source) {
        AtomicReference<Instant> latest = new AtomicReference<>(source.instant());
        InstantSource steady = () -> latest.accumulateAndGet(
                source.instant(),
                (previous, now) -> now.isBefore(previous)
                                && !now.plus(LARGEST_IGNORED_STEP_BACK).isBefore(previous)
                        ? previous
                        : now);
        return steady.withZone(ZoneOffset.UTC);
    }
}
