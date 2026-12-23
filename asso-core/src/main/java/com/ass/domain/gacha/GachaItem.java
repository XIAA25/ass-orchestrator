package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Something players collect.
 *
 * @param id null for a new one
 * @param imageId null for a new one, until its image is stored
 * @param authorId who created it from a creation; null for one the admin added
 * @param authorName the author's username, only read: saving looks at the id
 */
@RecordBuilder
public record GachaItem(
        Long id, String name, String description, long rarityId, Long imageId, Long authorId, String authorName) {}
