package com.ass.repositories;

import com.ass.entities.GachaItemEntity;
import com.ass.entities.OwnedItemEntity;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OwnedItemRepository extends JpaRepository<OwnedItemEntity, Long> {

    interface OwnedItemRow {
        GachaItemEntity getItem();

        Instant getUnlockedAt();
    }

    @Query(
            "select i as item, o.unlockedAt as unlockedAt from OwnedItemEntity o join GachaItemEntity i on i.id = o.itemId"
                    + " where o.userId = :userId order by o.unlockedAt desc, o.id desc")
    List<OwnedItemRow> findWithItemByUserId(@Param("userId") long userId);

    @Query("select o.itemId from OwnedItemEntity o where o.userId = :userId")
    Set<Long> findItemIdsByUserId(@Param("userId") long userId);

    @Query("select x.userId as userId, count(x) as score, max(x.unlockedAt) as reachedAt from OwnedItemEntity x"
            + " group by x.userId")
    List<LeaderboardScoreRow> findScores();

    @Query("select distinct o.itemId from OwnedItemEntity o")
    Set<Long> findDiscoveredItemIds();

    @Modifying
    @Query("delete from OwnedItemEntity o where o.itemId = :itemId")
    void deleteByItemId(@Param("itemId") long itemId);
}
