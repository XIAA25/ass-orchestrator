package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Somewhere to order food from. Never deleted, only switched off.
 *
 * @param mapsUrl a web link to its place on a map, or null
 * @param enabled whether new polls include it
 */
@RecordBuilder
public record Restaurant(Long id, String name, String mapsUrl, boolean enabled) {}
