package com.ass.picturesearch;

import com.ass.genericrepositories.PictureSearch;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.io.IOException;
import java.net.URI;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Searches with SearXNG, which asks several search engines at once, and downloads what they found. */
@Component
public class SearxngPictureSearch implements PictureSearch {

    private static final Logger log = LoggerFactory.getLogger(SearxngPictureSearch.class);

    private static final int REDIRECTS_MAX = 3;

    /** SearXNG's levels of safe search. There is a moderate one between them. */
    private static final int SAFE_SEARCH_OFF = 0;

    private static final int SAFE_SEARCH_STRICT = 2;

    @Autowired
    private RestClient searxngRestClient;

    @Autowired
    private RestClient pictureRestClient;

    @Autowired
    private PublicAddressChecker publicAddressChecker;

    @Value("${ass.picture-search.url:}")
    private String searxngUrl;

    @Override
    public List<String> search(String query, boolean nsfwAllowed) {
        if (searxngUrl.isBlank()) {
            return List.of();
        }
        try {
            SearchAnswer searchAnswer = searxngRestClient
                    .get()
                    .uri(
                            "/search?categories=images&format=json&safesearch={level}&q={query}",
                            nsfwAllowed ? SAFE_SEARCH_OFF : SAFE_SEARCH_STRICT,
                            query)
                    .retrieve()
                    .requiredBody(SearchAnswer.class);
            if (searchAnswer.results() == null) {
                log.warn("SearXNG's answer has no results");
                return List.of();
            }
            return searchAnswer.results().stream()
                    .map(Result::pictureAddress)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (RestClientException | IllegalStateException e) {
            log.warn("Searching for pictures failed: {}", e.getMessage());
            return List.of();
        }
    }

    @Override
    public Optional<byte[]> download(String address, int maxBytes) {
        try {
            URI uri = URI.create(address);
            for (int request = 0; request <= REDIRECTS_MAX; request++) {
                if (!publicAddressChecker.isPublic(uri)) {
                    return Optional.empty();
                }
                SiteAnswer siteAnswer = pictureRestClient
                        .get()
                        .uri(uri)
                        .exchange((clientRequest, clientResponse) -> read(clientResponse, maxBytes));
                if (siteAnswer.redirect() == null) {
                    return Optional.ofNullable(siteAnswer.data());
                }
                uri = uri.resolve(siteAnswer.redirect());
            }
        } catch (RestClientException | IllegalArgumentException e) {
            // Normal for a picture from the web: a slow site, one that is gone, or an address that isn't one.
            log.debug("A suggested picture can't be downloaded: {}", e.getMessage());
        }
        return Optional.empty();
    }

    private static SiteAnswer read(ClientHttpResponse clientResponse, int maxBytes) throws IOException {
        if (clientResponse.getStatusCode().is3xxRedirection()) {
            return new SiteAnswer(clientResponse.getHeaders().getLocation(), null);
        }
        if (!clientResponse.getStatusCode().is2xxSuccessful()) {
            return new SiteAnswer(null, null);
        }
        // One byte more than allowed is enough to know that it is too large.
        byte[] data = clientResponse.getBody().readNBytes(maxBytes + 1);
        return new SiteAnswer(null, data.length > maxBytes ? null : data);
    }

    /** Where a site sends us, or what it gave. Neither: it refused, or gave too much. */
    private record SiteAnswer(URI redirect, byte[] data) {}

    /** The only field used of SearXNG's answer. */
    record SearchAnswer(List<Result> results) {}

    record Result(@JsonProperty("img_src") String pictureAddress) {}
}
