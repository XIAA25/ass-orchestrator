package com.ass.queue.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// Enables @Scheduled for the turn-offer expiry task.
@Configuration
@EnableScheduling
public class QueueSchedulingConfig {}
