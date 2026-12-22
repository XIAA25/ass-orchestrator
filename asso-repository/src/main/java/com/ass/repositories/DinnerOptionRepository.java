package com.ass.repositories;

import com.ass.entities.DinnerOptionEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DinnerOptionRepository extends JpaRepository<DinnerOptionEntity, Long> {

    @Query("select o from DinnerOptionEntity o where o.pollId = :pollId")
    List<DinnerOptionEntity> findAllByPollId(@Param("pollId") long pollId);
}
