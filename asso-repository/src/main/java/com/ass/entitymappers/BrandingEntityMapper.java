package com.ass.entitymappers;

import com.ass.domain.settings.Branding;
import com.ass.domain.settings.BrandingBuilder;
import com.ass.entities.BrandingEntity;
import org.springframework.stereotype.Component;

// The branding row always exists, so there is no toEntity: changes are copied onto the loaded row.
@Component
public class BrandingEntityMapper {

    public Branding toDomain(BrandingEntity brandingEntity) {
        return BrandingBuilder.builder()
                .name(brandingEntity.getName())
                .primaryColor(brandingEntity.getPrimaryColor())
                .secondaryColor(brandingEntity.getSecondaryColor())
                .currencyName(brandingEntity.getCurrencyName())
                .playerAddress(brandingEntity.getPlayerAddress())
                .logoImageId(brandingEntity.getLogoImageId())
                .build();
    }

    /** Copies every field onto the loaded row, keeping its id and timestamps. */
    public void copyToEntity(Branding branding, BrandingEntity brandingEntity) {
        brandingEntity.setName(branding.name());
        brandingEntity.setPrimaryColor(branding.primaryColor());
        brandingEntity.setSecondaryColor(branding.secondaryColor());
        brandingEntity.setCurrencyName(branding.currencyName());
        brandingEntity.setPlayerAddress(branding.playerAddress());
        brandingEntity.setLogoImageId(branding.logoImageId());
    }
}
