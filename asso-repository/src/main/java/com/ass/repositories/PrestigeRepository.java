package com.ass.repositories;

import com.ass.entities.PrestigeEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PrestigeRepository extends JpaRepository<PrestigeEntity, Long> {

    @Query("select p from PrestigeEntity p where p.userId in :userIds order by p.id")
    List<PrestigeEntity> findAllByUserIds(@Param("userIds") Collection<Long> userIds);

    // One row per player: user id, number of prestiges.
    @Query("select p.userId, count(p) from PrestigeEntity p group by p.userId")
    List<Object[]> countPerPlayer();
}
