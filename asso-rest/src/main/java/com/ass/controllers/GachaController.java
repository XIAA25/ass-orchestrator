package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.domain.image.Image;
import com.ass.dto.OwnedItemDto;
import com.ass.dto.PlayerGachaDto;
import com.ass.dto.PullOutcomeDto;
import com.ass.dto.PullRequestDto;
import com.ass.dtomappers.OwnedItemDtoMapper;
import com.ass.dtomappers.PlayerGachaDtoMapper;
import com.ass.dtomappers.PullOutcomeDtoMapper;
import com.ass.facades.GachaFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/gacha")
@Tag(name = "Gacha", description = "Pulling, and one's own collection. Everything answers 409 without the meta-game")
public class GachaController {

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private GachaFacade gachaFacade;

    @Autowired
    private PlayerGachaDtoMapper playerGachaDtoMapper;

    @Autowired
    private PullOutcomeDtoMapper pullOutcomeDtoMapper;

    @Autowired
    private OwnedItemDtoMapper ownedItemDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "One's own balance, the price of a pull, and per rarity what one has and may create")
    public PlayerGachaDto getGacha() {
        return playerGachaDtoMapper.toDto(gachaFacade.getGacha(currentUserId()));
    }

    @PostMapping("/pulls")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Pull 1 to 1000 times",
            description = "All or nothing: 409 without the coins for all of them, or with too many creations waiting.")
    public PullOutcomeDto pull(@Valid @RequestBody PullRequestDto pullRequestDto) {
        return pullOutcomeDtoMapper.toDto(gachaFacade.pull(currentUserId(), pullRequestDto.count()));
    }

    @GetMapping("/items")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "One's own collection, the latest first")
    public List<OwnedItemDto> listOwnedItems() {
        return gachaFacade.listOwnedItems(currentUserId()).stream()
                .map(ownedItemDtoMapper::toDto)
                .toList();
    }

    // "version" is not read: it only makes the address of a new image a new one, so browsers can keep each for good.
    @GetMapping("/items/{id}/image")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "The image of an item one has; any other is not found")
    public ResponseEntity<byte[]> getItemImage(@PathVariable long id) {
        Image image = gachaFacade.getOwnedItemImage(currentUserId(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(
                        CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(image.data());
    }

    private long currentUserId() {
        return currentUserContextHolder.getCurrentUser().id();
    }
}
