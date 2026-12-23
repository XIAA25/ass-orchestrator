package com.ass.facades;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityOverview;
import com.ass.domain.image.Image;
import java.util.List;

/** The gacha (gacha spec). */
public interface GachaFacade {

    /** From the most common to the rarest, with how many items each has. */
    List<RarityOverview> listRarities();

    /**
     * Makes these all the rarities there are, in this order. One without an id is new, and an existing one that is missing
     * is removed: {@link com.ass.exceptions.RarityNotEmptyException} if it still has items. All at once, because the pull
     * chances have to add up to 100%.
     */
    List<RarityOverview> updateRarities(List<Rarity> rarities);

    /** Sorted by name. */
    List<GachaItem> listItems(long rarityId);

    /** Throws {@link com.ass.exceptions.GachaItemNameAlreadyTakenException} for a name in use, in any rarity. */
    GachaItem createItem(GachaItem gachaItem, byte[] image);

    /** Replaces the name, the description and the rarity, and the image unless {@code image} is null. */
    GachaItem updateItem(GachaItem gachaItem, byte[] image);

    void deleteItem(long id);

    Image getItemImage(long id);
}
