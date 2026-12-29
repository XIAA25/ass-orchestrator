package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A picture from the web that could be used for an item.
 *
 * @param id random, and only known to the server that suggested it: the picture's web address stays there
 */
@RecordBuilder
public record PictureSuggestion(String id) {}
