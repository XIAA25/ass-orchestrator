package com.ass.controllers;

import com.ass.dto.BrandingDto;
import com.ass.dtomappers.BrandingDtoMapper;
import com.ass.services.BrandingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Branding", description = "The arcade's name, colour and logo")
public class BrandingController {

    @Autowired
    private BrandingService brandingService;

    @Autowired
    private BrandingDtoMapper brandingDtoMapper;

    // Public: the login page shows the branding before anyone is logged in.
    @GetMapping("/api/branding")
    @PreAuthorize("permitAll()")
    @Operation(summary = "The arcade's name, colours, currency name and logo URL")
    public BrandingDto getBranding() {
        return brandingDtoMapper.toDto(brandingService.getBranding());
    }
}
