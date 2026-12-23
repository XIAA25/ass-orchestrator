package com.ass.repositories;

import com.ass.entities.GiftEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface GiftRepository extends JpaRepository<GiftEntity, Long> {

    @Query("select g from GiftEntity g where g.userId = :userId and g.seenAt is null order by g.id desc")
    List<GiftEntity> findUnseen(@Param("userId") long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update GiftEntity g set g.seenAt = :seenAt"
            + " where g.userId = :userId and g.id <= :lastGiftId and g.seenAt is null")
    void markSeen(@Param("userId") long userId, @Param("lastGiftId") long lastGiftId, @Param("seenAt") Instant seenAt);

    @Modifying
    @Query("delete from GiftEntity g where g.rarityId in :rarityIds")
    void deleteByRarityIds(@Param("rarityIds") Collection<Long> rarityIds);
}
