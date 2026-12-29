package com.ass.picturesearch;

import java.net.http.HttpClient;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

@Configuration
public class PictureSearchConfig {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(3);

    /** Longer than SearXNG itself waits for the search engines (searxng/settings.yml in the stack repository). */
    private static final Duration SEARCH_TIMEOUT = Duration.ofSeconds(10);

    private static final Duration DOWNLOAD_TIMEOUT = Duration.ofSeconds(8);

    @Bean
    public RestClient searxngRestClient(
            RestClient.Builder restClientBuilder, @Value("${ass.picture-search.url:}") String searxngUrl) {
        return restClientBuilder
                .baseUrl(searxngUrl)
                .requestFactory(requestFactory(SEARCH_TIMEOUT))
                .build();
    }

    /** For the pictures themselves, from any site. */
    @Bean
    public RestClient pictureRestClient(RestClient.Builder restClientBuilder) {
        return restClientBuilder
                .requestFactory(requestFactory(DOWNLOAD_TIMEOUT))
                // Some sites refuse a request that doesn't say what it comes from.
                .defaultHeader(HttpHeaders.USER_AGENT, "ass-orchestrator/1.0 (picture suggestions)")
                .build();
    }

    /** Redirects are not followed: SearxngPictureSearch does that itself, to check every address on the way. */
    private static JdkClientHttpRequestFactory requestFactory(Duration timeout) {
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(CONNECT_TIMEOUT)
                .followRedirects(HttpClient.Redirect.NEVER)
                .build());
        requestFactory.setReadTimeout(timeout);
        return requestFactory;
    }
}
