package com.ass.gacha;

import java.security.SecureRandom;
import java.util.random.RandomGenerator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RandomConfig {

    // Can't be predicted from earlier pulls, and is safe to use from several requests at once.
    @Bean
    public RandomGenerator randomGenerator() {
        return new SecureRandom();
    }
}
