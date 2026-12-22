package com.ass.repositories;

import com.ass.entities.ActivityOrderEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityOrderRepository extends JpaRepository<ActivityOrderEntity, Long> {

    @Query("select o.activityId from ActivityOrderEntity o where o.userId = :userId order by o.position")
    List<Long> findActivityIdsByUserId(@Param("userId") long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from ActivityOrderEntity o where o.userId = :userId")
    int deleteByUserId(@Param("userId") long userId);
}
