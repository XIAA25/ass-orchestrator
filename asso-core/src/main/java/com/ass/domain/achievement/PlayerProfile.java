package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * A player as another player sees them.
 *
 * @param permanentAchievements all of them, the hidden ones included
 * @param achievements what they have now, without the secret ones the viewer does not have
 * @param hiddenSecrets how many of those there are: all the viewer may know about them
 */
@RecordBuilder
public record PlayerProfile(
        long userId,
        String username,
        int permanentAchievements,
        int timesPrestiged,
        List<UnlockedAchievement> achievements,
        int hiddenSecrets) {}
