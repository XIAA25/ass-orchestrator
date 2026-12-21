package com.ass.domain.settings;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * How the installation presents itself: shown on every screen, including the login page.
 *
 * @param name the arcade's name, for example "XIAA-play"
 * @param primaryColor the main colour as {@code #rrggbb}, for what players act on; the dashboard derives its
 *     shades from it
 * @param secondaryColor the second colour as {@code #rrggbb}, for information accents (catch-ups, a player's
 *     place, links)
 * @param logoImageId the logo's image, or null when there is none
 */
@RecordBuilder
public record Branding(String name, String primaryColor, String secondaryColor, Long logoImageId) {}
