package com.ass.controllers;

import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.image.Image;
import com.ass.dto.AdminItemDto;
import com.ass.dto.RarityDto;
import com.ass.dto.UpdateRaritiesRequestDto;
import com.ass.dtomappers.AdminItemDtoMapper;
import com.ass.dtomappers.RarityDtoMapper;
import com.ass.dtomappers.UpdateRarityRequestDtoMapper;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/gacha")
@Tag(name = "Gacha (admin)", description = "The rarities and the items players collect")
public class AdminGachaController {

    @Autowired
    private GachaFacade gachaFacade;

    @Autowired
    private RarityDtoMapper rarityDtoMapper;

    @Autowired
    private UpdateRarityRequestDtoMapper updateRarityRequestDtoMapper;

    @Autowired
    private AdminItemDtoMapper adminItemDtoMapper;

    @GetMapping("/rarities")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "The rarities, from the most common to the rarest, with how many items each has")
    public List<RarityDto> listRarities() {
        return gachaFacade.listRarities().stream().map(rarityDtoMapper::toDto).toList();
    }

    @PutMapping("/rarities")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Replace all rarities at once: their pull chances must add up to 100%",
            description = "One that is missing is removed. That is refused (409) while it still has items.")
    public List<RarityDto> updateRarities(@Valid @RequestBody UpdateRaritiesRequestDto updateRaritiesRequestDto) {
        return gachaFacade
                .updateRarities(updateRaritiesRequestDto.rarities().stream()
                        .map(updateRarityRequestDtoMapper::toDomain)
                        .toList())
                .stream()
                .map(rarityDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/rarities/{rarityId}/items")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Every item of a rarity, sorted by name")
    public List<AdminItemDto> listItems(@PathVariable long rarityId) {
        return gachaFacade.listItems(rarityId).stream()
                .map(adminItemDtoMapper::toDto)
                .toList();
    }

    @PostMapping(path = "/items", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Add an item. The image is a PNG, JPEG or WebP of at most 10 MB",
            description =
                    "The image is stored with sides of at most 800 pixels. 409 when an item has that name already, in any rarity and ignoring capitals.")
    public AdminItemDto createItem(
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam long rarityId,
            @RequestPart("image") MultipartFile image)
            throws IOException {
        return adminItemDtoMapper.toDto(gachaFacade.createItem(
                GachaItemBuilder.builder()
                        .name(name)
                        .description(description)
                        .rarityId(rarityId)
                        .build(),
                image.getBytes()));
    }

    @PutMapping(path = "/items/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Change an item's name, description and rarity, and its image when one is sent")
    public AdminItemDto updateItem(
            @PathVariable long id,
            @RequestParam String name,
            @RequestParam String description,
            @RequestParam long rarityId,
            @RequestPart(name = "image", required = false) MultipartFile image)
            throws IOException {
        return adminItemDtoMapper.toDto(gachaFacade.updateItem(
                GachaItemBuilder.builder()
                        .id(id)
                        .name(name)
                        .description(description)
                        .rarityId(rarityId)
                        .build(),
                image == null ? null : image.getBytes()));
    }

    @DeleteMapping("/items/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Delete an item for good")
    public void deleteItem(@PathVariable long id) {
        gachaFacade.deleteItem(id);
    }

    // "version" is not read: it only makes the address of a new image a new one, so browsers can keep each for good.
    @GetMapping("/items/{id}/image")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "An item's image")
    public ResponseEntity<byte[]> getItemImage(@PathVariable long id) {
        Image image = gachaFacade.getItemImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(
                        CacheControl.maxAge(Duration.ofDays(365)).cachePrivate().immutable())
                .body(image.data());
    }
}
