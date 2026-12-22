package com.ass.repositories;

import com.ass.entities.DinnerResponseEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DinnerResponseRepository extends JpaRepository<DinnerResponseEntity, Long> {

    @Query("select r from DinnerResponseEntity r where r.pollId = :pollId")
    List<DinnerResponseEntity> findAllByPollId(@Param("pollId") long pollId);

    @Query("select r from DinnerResponseEntity r where r.pollId = :pollId and r.userId = :userId")
    Optional<DinnerResponseEntity> findByPollIdAndUserId(@Param("pollId") long pollId, @Param("userId") long userId);
}
