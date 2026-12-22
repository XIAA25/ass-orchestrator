package com.ass.dinner.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Enables @Scheduled for the deadline task, also without the queue module.
@Configuration
@EnableScheduling
public class DinnerSchedulingConfig {}
