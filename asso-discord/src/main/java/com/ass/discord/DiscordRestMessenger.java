package com.ass.discord;

import com.ass.genericrepositories.DiscordMessenger;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Discord's HTTP API: open (or reuse) the direct-message channel with the user, then post in it. */
@Component
public class DiscordRestMessenger implements DiscordMessenger {

    private static final Logger log = LoggerFactory.getLogger(DiscordRestMessenger.class);

    @Autowired
    private RestClient discordRestClient;

    @Value("${ass.discord.bot-token:}")
    private String botToken;

    @Override
    public boolean isAvailable() {
        return !botToken.isBlank();
    }

    @Override
    public void sendDirectMessage(String discordUserId, String message) {
        if (!isAvailable()) {
            return;
        }
        try {
            Channel channel = discordRestClient
                    .post()
                    .uri("/users/@me/channels")
                    .body(Map.of("recipient_id", discordUserId))
                    .retrieve()
                    .requiredBody(Channel.class);
            discordRestClient
                    .post()
                    .uri("/channels/{channelId}/messages", channel.id())
                    .body(Map.of("content", message))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientResponseException e) {
            // Typically 403 (the player shares no server with the bot or blocks its messages) or 401 (wrong token).
            log.warn(
                    "Discord refused a direct message: HTTP {}",
                    e.getStatusCode().value());
        } catch (RestClientException | IllegalStateException e) {
            log.warn("Discord direct message failed: {}", e.getMessage());
        }
    }

    /** The only field used of Discord's channel object. */
    record Channel(String id) {}
}
