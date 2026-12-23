package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Something players collect.
 *
 * @param id null for a new one
 * @param imageId null for a new one, until its image is stored
 */
@RecordBuilder
public record GachaItem(Long id, String name, String description, long rarityId, Long imageId) {}
