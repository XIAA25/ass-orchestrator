package com.ass.dtomappers;

import com.ass.domain.settings.Branding;
import com.ass.dto.BrandingDto;
import com.ass.dto.BrandingDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only. The logo is exposed as the URL that serves it.
@Component
public class BrandingDtoMapper {

    public BrandingDto toDto(Branding branding) {
        return BrandingDtoBuilder.builder()
                .name(branding.name())
                .primaryColor(branding.primaryColor())
                .secondaryColor(branding.secondaryColor())
                .currencyName(branding.currencyName())
                .playerAddress(branding.playerAddress())
                .logoUrl(branding.logoImageId() == null ? null : "/api/images/" + branding.logoImageId())
                .build();
    }
}
