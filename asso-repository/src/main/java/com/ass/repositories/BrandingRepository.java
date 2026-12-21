package com.ass.repositories;

import com.ass.entities.BrandingEntity;
import jakarta.persistence.LockModeType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface BrandingRepository extends JpaRepository<BrandingEntity, Long> {

    @Query("select b from BrandingEntity b order by b.id")
    List<BrandingEntity> findAllInOrder();

    // SELECT ... FOR UPDATE: held until the transaction ends.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from BrandingEntity b order by b.id")
    List<BrandingEntity> findAllInOrderForUpdate();
}
