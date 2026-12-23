package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.image.Image;
import com.ass.dto.GiftDto;
import com.ass.dto.ItemNameCheckDto;
import com.ass.dto.ItemNameCheckDtoBuilder;
import com.ass.dto.LeaderboardEntryDto;
import com.ass.dto.MarkGiftsSeenRequestDto;
import com.ass.dto.OwnedItemDto;
import com.ass.dto.PlayerCollectionDto;
import com.ass.dto.PlayerGachaDto;
import com.ass.dto.PullOutcomeDto;
import com.ass.dto.PullRequestDto;
import com.ass.dtomappers.GiftDtoMapper;
import com.ass.dtomappers.LeaderboardDtoMapper;
import com.ass.dtomappers.OwnedItemDtoMapper;
import com.ass.dtomappers.PlayerCollectionDtoMapper;
import com.ass.dtomappers.PlayerGachaDtoMapper;
import com.ass.dtomappers.PullOutcomeDtoMapper;
import com.ass.facades.GachaFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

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

    @Autowired
    private GiftDtoMapper giftDtoMapper;

    @Autowired
    private LeaderboardDtoMapper leaderboardDtoMapper;

    @Autowired
    private PlayerCollectionDtoMapper playerCollectionDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary =
                    "One's own balance and free pulls, the price of a pull, and per rarity what one has and may create")
    public PlayerGachaDto getGacha() {
        return playerGachaDtoMapper.toDto(gachaFacade.getGacha(currentUserId()));
    }

    @PostMapping("/pulls")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Pull 1 to 1000 times",
            description =
                    "All or nothing: Free pulls are used first. 409 without the coins for the rest, or with too many creations waiting.")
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

    @PostMapping(path = "/items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Create an item with one of one's own waiting creations, and own it at once",
            description =
                    "Answers like GET /api/gacha. The image is a PNG, JPEG or WebP of at most 10 MB. 409 without a creation of that rarity, or when an item has that name already.")
    public PlayerGachaDto useCreation(
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam long rarityId,
            @RequestPart("image") MultipartFile image)
            throws IOException {
        return playerGachaDtoMapper.toDto(gachaFacade.useCreation(
                currentUserId(),
                GachaItemBuilder.builder()
                        .name(name)
                        .description(description)
                        .rarityId(rarityId)
                        .build(),
                image.getBytes()));
    }

    @GetMapping("/items/name-check")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Whether an item in any rarity has this name, ignoring capitals and spaces around it")
    public ItemNameCheckDto checkItemName(@RequestParam String name) {
        return ItemNameCheckDtoBuilder.builder()
                .taken(gachaFacade.isItemNameTaken(currentUserId(), name))
                .build();
    }

    @GetMapping("/leaderboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Players by how many items they have, equal ones by who got there first")
    public List<LeaderboardEntryDto> getItemLeaderboard() {
        return gachaFacade.getLeaderboard(currentUserId()).stream()
                .map(leaderboardDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/players/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "The collection of a player; items the caller does not have are only counted")
    public PlayerCollectionDto getCollection(@PathVariable long userId) {
        return playerCollectionDtoMapper.toDto(gachaFacade.getCollection(currentUserId(), userId));
    }

    @GetMapping("/gifts/unseen")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "What an admin gave one and one did not mark as seen yet, newest first")
    public List<GiftDto> listUnseenGifts() {
        return gachaFacade.listUnseenGifts(currentUserId()).stream()
                .map(giftDtoMapper::toDto)
                .toList();
    }

    @PostMapping("/gifts/seen")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Mark one's own gifts as seen, up to and including this one")
    public void markGiftsSeen(@Valid @RequestBody MarkGiftsSeenRequestDto markGiftsSeenRequestDto) {
        gachaFacade.markGiftsSeen(currentUserId(), markGiftsSeenRequestDto.lastGiftId());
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
