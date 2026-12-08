package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Transaction;
import com.kilimochain.api.enums.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByMpesaReference(String mpesaReference);

    List<Transaction> findByStatus(TransactionStatus status);

    List<Transaction> findByBuyerRequestId(Long buyerRequestId);

    long countByStatus(TransactionStatus status);

    @Query("SELECT COALESCE(SUM(t.amount), 0) FROM Transaction t WHERE t.status = 'COMPLETED'")
    BigDecimal sumCompletedAmount();

    @Query("SELECT h.cropName, SUM(t.amount) FROM Transaction t JOIN t.buyerRequest br JOIN br.harvest h WHERE t.status = 'COMPLETED' GROUP BY h.cropName ORDER BY SUM(t.amount) DESC")
    List<Object[]> sumRevenueByTopCrops();
}
