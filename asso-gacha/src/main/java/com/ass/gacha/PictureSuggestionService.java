package com.ass.gacha;

import com.ass.domain.gacha.PictureSuggestion;
import com.ass.domain.gacha.PictureSuggestionBuilder;
import com.ass.domain.image.Image;
import com.ass.domain.image.ImageBuilder;
import com.ass.exceptions.InvalidImageException;
import com.ass.exceptions.PictureSuggestionNotFoundException;
import com.ass.genericrepositories.GachaSettingsCoreRepository;
import com.ass.genericrepositories.PictureSearch;
import com.ass.services.ImageService;
import com.ass.services.ImageShrinker;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.SequencedMap;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

/**
 * Pictures from the web to choose from for a new item (gacha spec, G-D13). A browser only gets random ids, never sends an
 * address: otherwise anyone logged in could make the server fetch whatever they like.
 */
@Service
public class PictureSuggestionService {

    /** Ten times "Other pictures" in the dashboard, which shows six at a time. */
    static final int SUGGESTIONS_MAX = 60;

    /** Twice what is stored: the player still cuts a square out of it, and can zoom in. */
    static final int PICTURE_MAX_SIDE = 1600;

    /** The last 80 or so searches. An older suggestion is not found, and searching again gives new ones. */
    static final int REMEMBERED_MAX = 5000;

    @Autowired
    private PictureSearch pictureSearch;

    @Autowired
    private GachaSettingsCoreRepository gachaSettingsCoreRepository;

    @Autowired
    private ImageShrinker imageShrinker;

    /** Id to web address, the oldest first. Not in the database: after a restart, searching again is enough. */
    private final SequencedMap<String, String> addresses = new LinkedHashMap<>();

    public List<PictureSuggestion> suggestPictures(String name) {
        String query = name.trim();
        if (query.isEmpty() || query.length() > GachaItemService.NAME_MAX_LENGTH) {
            return List.of();
        }
        boolean nsfwAllowed = gachaSettingsCoreRepository.find().nsfwPicturesAllowed();
        return pictureSearch.search(query, nsfwAllowed).stream()
                .distinct()
                .limit(SUGGESTIONS_MAX)
                .map(this::remember)
                .toList();
    }

    public Image getSuggestedPicture(String id) {
        byte[] original = pictureSearch
                .download(requireAddress(id), GachaItemService.IMAGE_MAX_BYTES)
                .orElseThrow(() -> new PictureSuggestionNotFoundException(id));
        try {
            byte[] small = imageShrinker.shrink(original, GachaItemService.IMAGE_MAX_BYTES, PICTURE_MAX_SIDE);
            return ImageBuilder.builder()
                    .contentType(ImageService.detectContentType(small))
                    .data(small)
                    .build();
        } catch (InvalidImageException e) {
            // A web page instead of the picture, or a kind of picture we don't accept: the same to the player.
            throw new PictureSuggestionNotFoundException(id);
        }
    }

    private PictureSuggestion remember(String address) {
        String id = UUID.randomUUID().toString();
        synchronized (addresses) {
            addresses.put(id, address);
            if (addresses.size() > REMEMBERED_MAX) {
                addresses.pollFirstEntry();
            }
        }
        return PictureSuggestionBuilder.builder().id(id).build();
    }

    private String requireAddress(String id) {
        synchronized (addresses) {
            String address = addresses.get(id);
            if (address == null) {
                throw new PictureSuggestionNotFoundException(id);
            }
            return address;
        }
    }
}
