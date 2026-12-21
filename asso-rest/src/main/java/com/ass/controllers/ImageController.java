package com.ass.controllers;

import com.ass.domain.image.Image;
import com.ass.services.ImageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Images")
public class ImageController {

    @Autowired
    private ImageService imageService;

    // Public: the logo is shown on the login page. An image's bytes never change (a replacement is a new
    // image with a new id), so browsers may keep it for a year without asking again (ADR-004).
    @GetMapping("/api/images/{id}")
    @PreAuthorize("permitAll()")
    @Operation(summary = "An image's bytes, cacheable for good")
    public ResponseEntity<byte[]> getImage(@PathVariable long id) {
        Image image = imageService.getImage(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(
                        CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())
                .eTag(image.sha256())
                .body(image.data());
    }
}
