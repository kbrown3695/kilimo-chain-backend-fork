// ── TransactionRepository.java ────────────────────────────────────
package com.kilimochain.api.repository;
 
import com.kilimochain.api.entity.Transaction;
import com.kilimochain.api.entity.Transaction.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
 
@Repository
public interface TransactionRepository extends JpaRepository<Transaction, Long> {
    Optional<Transaction> findByMpesaReference(String mpesaReference);
    List<Transaction> findByStatus(TransactionStatus status);
    List<Transaction> findByBuyerRequestId(Long buyerRequestId);
}