package com.ass.repositories;

import com.ass.entities.GachaItemEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GachaItemRepository extends JpaRepository<GachaItemEntity, Long> {

    interface RarityCount {
        long getRarityId();

        int getItems();
    }

    @Query("select i from GachaItemEntity i where i.rarityId = :rarityId order by lower(i.name)")
    List<GachaItemEntity> findByRarityIdOrderByName(@Param("rarityId") long rarityId);

    @Query("select i.rarityId as rarityId, count(i) as items from GachaItemEntity i group by i.rarityId")
    List<RarityCount> countByRarity();

    // lower(...) on both sides matches the ux_gacha_item_name_lower index.
    @Query("select i from GachaItemEntity i where lower(i.name) = lower(:name)")
    Optional<GachaItemEntity> findByNameIgnoreCase(@Param("name") String name);
}
