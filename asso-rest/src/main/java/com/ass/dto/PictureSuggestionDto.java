package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param imageUrl answers 404 when the picture's site doesn't give it: then skip this one */
@RecordBuilder
public record PictureSuggestionDto(String imageUrl) {}
