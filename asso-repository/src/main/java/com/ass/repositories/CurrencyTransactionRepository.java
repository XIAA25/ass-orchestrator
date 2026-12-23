package com.ass.repositories;

import com.ass.entities.CurrencyTransactionEntity;
import java.math.BigDecimal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CurrencyTransactionRepository extends JpaRepository<CurrencyTransactionEntity, Long> {

    /** A PostgreSQL transaction-level advisory lock, as for the queues (see QueueEntryRepository). */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(:key)", nativeQuery = true)
    Integer lockWithAdvisoryLock(@Param("key") long key);

    @Query("select coalesce(sum(t.amount), 0) from CurrencyTransactionEntity t where t.userId = :userId")
    BigDecimal sumAmounts(@Param("userId") long userId);
}
