package com.ass.repositories;

import com.ass.entities.ActivityEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ActivityRepository extends JpaRepository<ActivityEntity, Long> {

    @Query("select a from ActivityEntity a order by lower(a.name)")
    List<ActivityEntity> findAllOrderByName();

    @Query("select a from ActivityEntity a where a.enabled = true order by lower(a.name)")
    List<ActivityEntity> findAllEnabledOrderByName();

    // lower(...) on both sides matches the ux_queue_activity_name_lower index.
    @Query("select a from ActivityEntity a where lower(a.name) = lower(:name)")
    Optional<ActivityEntity> findByNameIgnoreCase(@Param("name") String name);
}
