package com.ass.repositories;

import com.ass.entities.ArcadeSessionEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ArcadeSessionRepository extends JpaRepository<ArcadeSessionEntity, Long> {

    @Query("select s from ArcadeSessionEntity s where s.endedAt is null order by s.id desc limit 1")
    Optional<ArcadeSessionEntity> findRunning();

    @Query("select s from ArcadeSessionEntity s order by s.startedAt desc, s.id desc")
    List<ArcadeSessionEntity> findAllNewestFirst();
}
