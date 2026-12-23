package com.ass.genericrepositories;

import com.ass.domain.gacha.GachaItem;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface GachaItemCoreRepository {

    List<GachaItem> findAll();

    /** Sorted by name, ignoring case. */
    List<GachaItem> findByRarityId(long rarityId);

    /** By rarity id; a rarity without items is missing. */
    Map<Long, Integer> countByRarityId();

    Optional<GachaItem> findById(long id);

    Optional<GachaItem> findByNameIgnoreCase(String name);

    /**
     * Inserts a new item (null id) or updates an existing one. Throws
     * {@link com.ass.exceptions.GachaItemNameAlreadyTakenException} when the database's case-insensitive unique index
     * rejects the name.
     */
    GachaItem save(GachaItem gachaItem);

    void deleteById(long id);
}
