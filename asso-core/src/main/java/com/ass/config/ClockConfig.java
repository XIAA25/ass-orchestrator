package com.ass.config;

import java.time.Clock;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    // Ticks in microseconds, PostgreSQL's timestamp precision: an instant the backend computes is exactly
    // the one it stores, so a value returned right after a write equals the same value read back later.
    // (With nanoseconds, PostgreSQL rounded them and the same pause time came back different.)
    @Bean
    public Clock clock() {
        return Clock.tick(Clock.systemUTC(), Duration.of(1, ChronoUnit.MICROS));
    }
}
