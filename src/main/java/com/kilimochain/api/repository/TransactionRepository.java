package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Transaction;
import com.kilimochain.api.entity.Transaction.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByMpesaReference(String mpesaReference);

    List<Transaction> findByStatus(TransactionStatus status);

    List<Transaction> findByBuyerRequestId(Long buyerRequestId);

    long countByStatus(TransactionStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.status = 'COMPLETED'")
    BigDecimal sumCompletedAmount();
}
