package com.ass.genericrepositories;

import com.ass.domain.gacha.Rarity;
import java.util.List;

public interface RarityCoreRepository {

    /** In the admin's order, from the most common to the rarest. */
    List<Rarity> findAll();

    /**
     * Makes these all the rarities there are, in this order: updates those with an id, inserts those without, and deletes
     * the others, which must have no items.
     */
    void replaceAll(List<Rarity> rarities);
}
