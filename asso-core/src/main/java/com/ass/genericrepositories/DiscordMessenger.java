package com.ass.genericrepositories;

/** Sends direct messages through the arcade's Discord bot. Implemented in asso-discord. */
public interface DiscordMessenger {

    /** Whether this installation has a Discord bot (a bot token is configured). */
    boolean isAvailable();

    /**
     * Sends one direct message. Never throws and is never retried: a message is a comfort, and one that arrives late
     * would announce a turn that is gone. Failures are logged.
     */
    void sendDirectMessage(String discordUserId, String message);
}
