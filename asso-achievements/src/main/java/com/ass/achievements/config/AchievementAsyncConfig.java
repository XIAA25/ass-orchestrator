package com.ass.achievements.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

// Enables @Async, so that achievements are checked in the background. The Discord module enables it too; this one must
// not depend on that.
@Configuration
@EnableAsync
public class AchievementAsyncConfig {}
