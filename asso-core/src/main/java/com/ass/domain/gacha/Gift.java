package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * What an admin gave a player.
 *
 * @param id null for a new one
 * @param rarityId of the creations; null for the other kinds
 * @param rarityName only read: saving looks at the id
 */
@RecordBuilder
public record Gift(Long id, long userId, GiftKind kind, int amount, Long rarityId, String rarityName) {}
