package com.ass.facades;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaSettings;
import com.ass.domain.gacha.GachaSettingsOverview;
import com.ass.domain.gacha.Gift;
import com.ass.domain.gacha.OwnedItem;
import com.ass.domain.gacha.PictureSuggestion;
import com.ass.domain.gacha.PlayerCollection;
import com.ass.domain.gacha.PlayerGacha;
import com.ass.domain.gacha.PullOutcome;
import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityOverview;
import com.ass.domain.image.Image;
import com.ass.domain.leaderboard.LeaderboardEntry;
import java.util.List;

/** The gacha (gacha spec). */
public interface GachaFacade {

    /** From the most common to the rarest, with how many items each has. */
    List<RarityOverview> listRarities();

    /**
     * Makes these all the rarities there are, in this order. One without an id is new, and an existing one that is missing
     * is removed, with the creations waiting for it: {@link com.ass.exceptions.RarityNotEmptyException} if it still has
     * items. All at once, because the pull
     * chances have to add up to 100%.
     */
    List<RarityOverview> updateRarities(List<Rarity> rarities);

    /** Sorted by name. */
    List<GachaItem> listItems(long rarityId);

    /**
     * Added by the admin, so without an author. Throws
     * {@link com.ass.exceptions.GachaItemNameAlreadyTakenException} for a name in use, in any rarity.
     */
    GachaItem createItem(GachaItem gachaItem, byte[] image);

    /** Replaces the name, the description and the rarity, and the image unless {@code image} is null. The author stays. */
    GachaItem updateItem(GachaItem gachaItem, byte[] image);

    /** Also takes it out of every collection. */
    void deleteItem(long id);

    Image getItemImage(long id);

    GachaSettingsOverview getSettings();

    GachaSettingsOverview updateSettings(GachaSettings gachaSettings);

    /** Throws {@link com.ass.exceptions.MetaGameOffException} for a player without the meta-game, like all below. */
    PlayerGacha getGacha(long userId);

    /**
     * Pays for all of these pulls, free ones first, and does them, or none: {@link com.ass.exceptions.CannotAffordPullsException} without
     * the coins, {@link com.ass.exceptions.TooManyCreationsWaitingException} with a full bank.
     */
    PullOutcome pull(long userId, int count);

    /**
     * Uses one of the player's waiting creations of the item's rarity: they become its author and own it at once. Throws
     * {@link com.ass.exceptions.NoCreationWaitingException} without one.
     */
    PlayerGacha useCreation(long userId, GachaItem gachaItem, byte[] image);

    /** Whether an item in any rarity has this name, ignoring capitals and spaces around it. */
    boolean isItemNameTaken(long userId, String name);

    /**
     * Pictures from the web for an item with this name, the best match first. Empty when nothing is found, or when the
     * search doesn't work or is switched off.
     */
    List<PictureSuggestion> suggestPictures(String name);

    /**
     * One suggested picture, shrunk like an uploaded one. Throws
     * {@link com.ass.exceptions.PictureSuggestionNotFoundException} when its site doesn't give it, which is normal.
     */
    Image getSuggestedPicture(String id);

    /**
     * From an admin, like the two below. It can't be taken back, and the player is told. Throws
     * {@link com.ass.exceptions.GiftNotAllowedException} for one who is banned or has the meta-game off.
     */
    void giveCoins(long userId, int amount);

    void giveFreePulls(long userId, int amount);

    /** Also to a player with a full bank, who then can't pull until there is room. */
    void giveCreations(long userId, long rarityId, int amount);

    /** The gifts the player did not mark as seen yet, newest first. */
    List<Gift> listUnseenGifts(long userId);

    /** This one and every earlier one. */
    void markGiftsSeen(long userId, long lastGiftId);

    /** The player's collection, the latest first. */
    List<OwnedItem> listOwnedItems(long userId);

    /** Everyone with an item, the most first, and equal numbers by who got there first. */
    List<LeaderboardEntry> getLeaderboard(long viewerId);

    /**
     * What a player has, as the viewer may see it: items the viewer doesn't have are only counted. Throws
     * {@link com.ass.exceptions.UserNotFoundException} for a player who can't be on the leaderboard.
     */
    PlayerCollection getCollection(long viewerId, long playerId);

    /** Throws {@link com.ass.exceptions.GachaItemNotFoundException} for an item the player doesn't have. */
    Image getOwnedItemImage(long userId, long itemId);
}
