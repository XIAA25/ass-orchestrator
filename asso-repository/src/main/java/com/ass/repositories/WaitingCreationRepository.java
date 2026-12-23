package com.ass.repositories;

import com.ass.entities.WaitingCreationEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WaitingCreationRepository extends JpaRepository<WaitingCreationEntity, Long> {

    interface RarityCount {
        long getRarityId();

        int getCreations();
    }

    @Query("select c.rarityId as rarityId, count(c) as creations from WaitingCreationEntity c where c.userId = :userId"
            + " group by c.rarityId")
    List<RarityCount> countByRarity(@Param("userId") long userId);

    @Query("select c.rarityId as rarityId, count(c) as creations from WaitingCreationEntity c group by c.rarityId")
    List<RarityCount> countAllByRarity();

    Optional<WaitingCreationEntity> findFirstByUserIdAndRarityIdOrderById(long userId, long rarityId);

    @Modifying
    @Query("delete from WaitingCreationEntity c where c.rarityId in :rarityIds")
    void deleteByRarityIds(@Param("rarityIds") Collection<Long> rarityIds);
}
