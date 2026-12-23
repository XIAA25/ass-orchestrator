package com.ass.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class ClockConfigTest {

    private static final Instant START = Instant.parse("2026-12-23T20:00:00Z");

    private final AtomicReference<Instant> computerTime = new AtomicReference<>(START);
    private final Clock clock = ClockConfig.ignoringSmallStepsBack(computerTime::get);

    @Test
    void theClockHasMicrosecondPrecisionLikeTheDatabase() {
        Clock clock = new ClockConfig().clock();

        for (int sample = 0; sample < 1000; sample++) {
            Instant instant = clock.instant();
            assertThat(instant.getNano() % 1_000).isZero();
        }
    }

    @Test
    void itFollowsTheComputerForwards() {
        assertThat(clock.instant()).isEqualTo(START);
        assertThat(timeWhenTheComputerSays(START.plusMillis(1))).isEqualTo(START.plusMillis(1));
        assertThat(timeWhenTheComputerSays(START.plusSeconds(3600))).isEqualTo(START.plusSeconds(3600));
    }

    @Test
    void aSmallStepBackRepeatsTheLatestTimeUntilTheComputerCaughtUp() {
        assertThat(timeWhenTheComputerSays(START.minusMillis(1700))).isEqualTo(START);
        assertThat(timeWhenTheComputerSays(START.minusMillis(1))).isEqualTo(START);
        assertThat(timeWhenTheComputerSays(START.plusMillis(5))).isEqualTo(START.plusMillis(5));
        assertThat(timeWhenTheComputerSays(START.plusMillis(5).minusSeconds(10)))
                .isEqualTo(START.plusMillis(5));
    }

    @Test
    void aLargeCorrectionIsFollowed() {
        assertThat(timeWhenTheComputerSays(START.minusSeconds(3600))).isEqualTo(START.minusSeconds(3600));
        assertThat(timeWhenTheComputerSays(START.minusSeconds(3599))).isEqualTo(START.minusSeconds(3599));
    }

    private Instant timeWhenTheComputerSays(Instant time) {
        computerTime.set(time);
        return clock.instant();
    }
}
