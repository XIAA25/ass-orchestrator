package com.ass.domain.settings;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * How the installation presents itself: shown on every screen, including the login page.
 *
 * @param name the arcade's name, for example "XIAA-play"
 * @param primaryColor the main colour as {@code #rrggbb}; the dashboard derives every other shade from it
 * @param logoImageId the logo's image, or null when there is none
 */
@RecordBuilder
public record Branding(String name, String primaryColor, Long logoImageId) {}
