package com.ass.dinner;

import com.ass.domain.dinner.DinnerSettings;
import com.ass.domain.dinner.Restaurant;
import com.ass.domain.dinner.RestaurantBuilder;
import com.ass.exceptions.InvalidDinnerInputException;
import com.ass.exceptions.RestaurantNameAlreadyTakenException;
import com.ass.genericrepositories.DinnerCoreRepository;
import com.ass.genericrepositories.DinnerSettingsCoreRepository;
import com.ass.genericrepositories.RestaurantCoreRepository;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** What the admin prepares for the next poll: the restaurants and the length of each phase. */
@Service
public class DinnerAdministrationService {

    static final int NAME_MAX_LENGTH = 80;
    static final int MAPS_URL_MAX_LENGTH = 500;
    static final int MINUTES_MIN = 1;
    static final int MINUTES_MAX = 180;

    @Autowired
    private DinnerCoreRepository dinnerCoreRepository;

    @Autowired
    private RestaurantCoreRepository restaurantCoreRepository;

    @Autowired
    private DinnerSettingsCoreRepository dinnerSettingsCoreRepository;

    public List<Restaurant> listRestaurants() {
        return restaurantCoreRepository.findAll();
    }

    /** Creates (null id) or updates a restaurant. */
    @Transactional
    public Restaurant saveRestaurant(Restaurant restaurant) {
        dinnerCoreRepository.lockDinner();
        String name = restaurant.name().trim();
        if (name.isEmpty() || name.length() > NAME_MAX_LENGTH) {
            throw new InvalidDinnerInputException(
                    String.format("The restaurant's name must be 1 to %d characters", NAME_MAX_LENGTH));
        }
        restaurantCoreRepository
                .findByNameIgnoreCase(name)
                .filter(existing -> !existing.id().equals(restaurant.id()))
                .ifPresent(existing -> {
                    throw new RestaurantNameAlreadyTakenException(name);
                });
        return restaurantCoreRepository.save(RestaurantBuilder.builder(restaurant)
                .name(name)
                .mapsUrl(validMapsUrl(restaurant.mapsUrl()))
                .build());
    }

    public DinnerSettings getSettings() {
        return dinnerSettingsCoreRepository.find();
    }

    @Transactional
    public DinnerSettings updateSettings(DinnerSettings dinnerSettings) {
        dinnerCoreRepository.lockDinner();
        requireMinutes(dinnerSettings.votingMinutes(), "vote");
        requireMinutes(dinnerSettings.orderingMinutes(), "order");
        return dinnerSettingsCoreRepository.save(dinnerSettings);
    }

    private static void requireMinutes(int minutes, String action) {
        if (minutes < MINUTES_MIN || minutes > MINUTES_MAX) {
            throw new InvalidDinnerInputException(String.format(
                    "The time to %s must be between %d and %d minutes", action, MINUTES_MIN, MINUTES_MAX));
        }
    }

    // Only a web address: everyone can tap the link, and one starting with "javascript:" would run in their page.
    private static String validMapsUrl(String mapsUrl) {
        if (mapsUrl == null || mapsUrl.isBlank()) {
            return null;
        }
        String trimmed = mapsUrl.trim();
        if (trimmed.length() > MAPS_URL_MAX_LENGTH || !isWebAddress(trimmed)) {
            throw new InvalidDinnerInputException(String.format(
                    "The map link must be a web address (https://...) of at most %d characters", MAPS_URL_MAX_LENGTH));
        }
        return trimmed;
    }

    private static boolean isWebAddress(String text) {
        try {
            URI uri = new URI(text);
            return ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && uri.getHost() != null;
        } catch (URISyntaxException e) {
            // Not an address at all: refused like any other wrong one.
            return false;
        }
    }
}
