package com.ass.repositories;

import com.ass.entities.RarityEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RarityRepository extends JpaRepository<RarityEntity, Long> {

    @Query("select r from RarityEntity r order by r.position")
    List<RarityEntity> findAllOrderByPosition();
}
