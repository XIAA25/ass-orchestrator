package com.ass.services;

import com.ass.domain.settings.Branding;
import com.ass.domain.settings.BrandingBuilder;
import com.ass.exceptions.InvalidBrandingException;
import com.ass.genericrepositories.BrandingCoreRepository;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The installation's branding (name, colours, currency name, logo, address for players), set by the admin. Every change locks the branding
 * first, so two changes (and the logo they replace) run one after another and no replaced logo is left
 * behind.
 */
@Service
public class BrandingService {

    static final int NAME_MAX_LENGTH = 40;
    static final int CURRENCY_NAME_MAX_LENGTH = 30;
    // Logos stay in the installation's own database and network, so they can be generous.
    static final int LOGO_MAX_BYTES = 5 * 1024 * 1024;
    private static final Pattern COLOR_PATTERN = Pattern.compile("#[0-9a-fA-F]{6}");

    @Autowired
    private BrandingCoreRepository brandingCoreRepository;

    @Autowired
    private ImageService imageService;

    public Branding getBranding() {
        return brandingCoreRepository.find();
    }

    /** Replaces the name, both colours and the currency's name; the logo is kept. */
    @Transactional
    public Branding update(String name, String primaryColor, String secondaryColor, String currencyName) {
        String trimmedName = name == null ? "" : name.trim();
        if (trimmedName.isEmpty() || trimmedName.length() > NAME_MAX_LENGTH) {
            throw new InvalidBrandingException("Name must be 1 to " + NAME_MAX_LENGTH + " characters long");
        }
        requireColor(primaryColor);
        requireColor(secondaryColor);
        String trimmedCurrencyName = currencyName == null ? "" : currencyName.trim();
        if (trimmedCurrencyName.isEmpty() || trimmedCurrencyName.length() > CURRENCY_NAME_MAX_LENGTH) {
            throw new InvalidBrandingException(
                    "The currency's name must be 1 to " + CURRENCY_NAME_MAX_LENGTH + " characters long");
        }
        Branding current = brandingCoreRepository.findForUpdate();
        return brandingCoreRepository.save(BrandingBuilder.builder(current)
                .name(trimmedName)
                .primaryColor(primaryColor.toLowerCase(Locale.ROOT))
                .secondaryColor(secondaryColor.toLowerCase(Locale.ROOT))
                .currencyName(trimmedCurrencyName)
                .build());
    }

    private static void requireColor(String color) {
        if (color == null || !COLOR_PATTERN.matcher(color).matches()) {
            throw new InvalidBrandingException("Colours must be written as #rrggbb, for example #f97316");
        }
    }

    /** Sets where players open the dashboard, for the QR code; empty removes it. */
    @Transactional
    public Branding setPlayerAddress(String playerAddress) {
        String normalized = PlayerAddress.normalize(playerAddress);
        Branding current = brandingCoreRepository.findForUpdate();
        return brandingCoreRepository.save(
                BrandingBuilder.builder(current).playerAddress(normalized).build());
    }

    /** Stores a new logo (PNG, JPEG or WebP, at most 5 MB) and deletes the one it replaces. */
    @Transactional
    public Branding setLogo(byte[] data) {
        Branding current = brandingCoreRepository.findForUpdate();
        long logoImageId = imageService.create(data, LOGO_MAX_BYTES);
        Branding updated = brandingCoreRepository.save(
                BrandingBuilder.builder(current).logoImageId(logoImageId).build());
        if (current.logoImageId() != null) {
            imageService.delete(current.logoImageId());
        }
        return updated;
    }

    /** Removes the logo, if any. */
    @Transactional
    public Branding removeLogo() {
        Branding current = brandingCoreRepository.findForUpdate();
        if (current.logoImageId() == null) {
            return current;
        }
        Branding updated = brandingCoreRepository.save(
                BrandingBuilder.builder(current).logoImageId(null).build());
        imageService.delete(current.logoImageId());
        return updated;
    }
}
