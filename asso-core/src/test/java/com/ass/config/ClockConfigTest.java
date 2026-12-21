package com.ass.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ClockConfigTest {

    @Test
    void theClockHasMicrosecondPrecisionLikeTheDatabase() {
        Clock clock = new ClockConfig().clock();

        for (int sample = 0; sample < 1000; sample++) {
            Instant instant = clock.instant();
            assertThat(instant.getNano() % 1_000).isZero();
        }
    }
}
