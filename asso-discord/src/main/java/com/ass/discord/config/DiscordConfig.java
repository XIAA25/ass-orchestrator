package com.ass.discord.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.web.client.RestClient;

// Enables @Async, so that messages are sent in the background.
@Configuration
@EnableAsync
public class DiscordConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);

    @Bean
    public RestClient discordRestClient(
            RestClient.Builder restClientBuilder,
            @Value("${ass.discord.api-url}") String apiUrl,
            @Value("${ass.discord.bot-token:}") String botToken) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
        requestFactory.setReadTimeout(READ_TIMEOUT);
        return restClientBuilder
                .baseUrl(apiUrl)
                .requestFactory(requestFactory)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bot " + botToken)
                // Discord asks every bot to identify itself in this form.
                .defaultHeader(HttpHeaders.USER_AGENT, "DiscordBot (self-hosted, 1.0)")
                .build();
    }
}
