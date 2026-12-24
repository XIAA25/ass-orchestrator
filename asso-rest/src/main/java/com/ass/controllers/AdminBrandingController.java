package com.ass.controllers;

import com.ass.dto.BrandingDto;
import com.ass.dto.UpdateBrandingRequestDto;
import com.ass.dto.UpdatePlayerAddressRequestDto;
import com.ass.dtomappers.BrandingDtoMapper;
import com.ass.services.BrandingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.io.IOException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/branding")
@Tag(name = "Branding (admin)", description = "Change the arcade's name, colour and logo")
public class AdminBrandingController {

    @Autowired
    private BrandingService brandingService;

    @Autowired
    private BrandingDtoMapper brandingDtoMapper;

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace the arcade's name, both colours and the currency's name; the logo is kept")
    public BrandingDto update(@Valid @RequestBody UpdateBrandingRequestDto updateBrandingRequestDto) {
        return brandingDtoMapper.toDto(brandingService.update(
                updateBrandingRequestDto.name(),
                updateBrandingRequestDto.primaryColor(),
                updateBrandingRequestDto.secondaryColor(),
                updateBrandingRequestDto.currencyName()));
    }

    @PutMapping("/player-address")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Set where players open the dashboard, for the QR code; empty removes it")
    public BrandingDto setPlayerAddress(@RequestBody UpdatePlayerAddressRequestDto updatePlayerAddressRequestDto) {
        return brandingDtoMapper.toDto(brandingService.setPlayerAddress(updatePlayerAddressRequestDto.playerAddress()));
    }

    @PutMapping(path = "/logo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Upload the logo: PNG, JPEG or WebP, at most 5 MB. Replaces the previous one")
    public BrandingDto setLogo(@RequestPart("file") MultipartFile file) throws IOException {
        return brandingDtoMapper.toDto(brandingService.setLogo(file.getBytes()));
    }

    @DeleteMapping("/logo")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove the logo")
    public BrandingDto removeLogo() {
        return brandingDtoMapper.toDto(brandingService.removeLogo());
    }
}
