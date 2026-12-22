package com.ass.discord;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.events.TurnOfferedBuilder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TurnOfferedListenerTest {

    @ParameterizedTest
    @CsvSource({"30,30 seconds", "60,1 minute", "90,90 seconds", "120,2 minutes"})
    void theMessageNamesTheActivityAndTheTimeToAccept(long secondsToAccept, String inWords) {
        assertThat(TurnOfferedListener.message(TurnOfferedBuilder.builder()
                        .userId(1)
                        .activityName("maimai")
                        .secondsToAccept(secondsToAccept)
                        .build()))
                .isEqualTo("It's your turn on maimai! You have " + inWords + " to accept.");
    }
}
