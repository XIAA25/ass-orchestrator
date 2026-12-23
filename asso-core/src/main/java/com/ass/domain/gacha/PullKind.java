package com.ass.domain.gacha;

public enum PullKind {
    NEW_ITEM,
    /** An item the player already has, sold at once. */
    DUPLICATE,
    /** The right to create an item of the rarity. */
    CREATION
}
