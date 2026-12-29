package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param pullPrice what one pull costs, in the arcade's currency
 * @param maxWaitingCreations with this many creations waiting, a player can't pull until they used some
 * @param prestigeBonusPercent how much more duplicates pay for every prestige
 * @param maxBonusPrestiges prestiges past this number add no bonus
 * @param nsfwPicturesAllowed whether pictures suggested for a new item may be explicit
 */
@RecordBuilder
public record GachaSettings(
        int pullPrice,
        int maxWaitingCreations,
        int prestigeBonusPercent,
        int maxBonusPrestiges,
        boolean nsfwPicturesAllowed) {

    /** How many percent more duplicates pay a player who prestiged this often. */
    public int bonusPercentAfter(int timesPrestiged) {
        return prestigeBonusPercent * Math.min(timesPrestiged, maxBonusPrestiges);
    }
}
