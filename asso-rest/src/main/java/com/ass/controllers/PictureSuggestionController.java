package com.ass.controllers;

import com.ass.domain.image.Image;
import com.ass.dto.PictureSuggestionDto;
import com.ass.dtomappers.PictureSuggestionDtoMapper;
import com.ass.facades.GachaFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Apart from GachaController: the admin's own page uses it too, also while their meta-game is off.
@RestController
@RequestMapping("/api/gacha/picture-suggestions")
@Tag(name = "Picture suggestions", description = "Pictures from the web to choose from for an item")
public class PictureSuggestionController {

    @Autowired
    private GachaFacade gachaFacade;

    @Autowired
    private PictureSuggestionDtoMapper pictureSuggestionDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Pictures for an item with this name, the best match first, at most 60",
            description = "Empty when nothing is found, or when the search doesn't work or is switched off.")
    public List<PictureSuggestionDto> suggestPictures(@RequestParam String name) {
        return gachaFacade.suggestPictures(name).stream()
                .map(pictureSuggestionDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}/image")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "One suggested picture, with sides of at most 1600 pixels",
            description = "404 when its site doesn't give it. To use it, upload it like any other image.")
    public ResponseEntity<byte[]> getSuggestedPicture(@PathVariable String id) {
        Image image = gachaFacade.getSuggestedPicture(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(image.data());
    }
}
