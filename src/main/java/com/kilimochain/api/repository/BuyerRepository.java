// ── BuyerRepository.java ──────────────────────────────────────────
package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.enums.BuyerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BuyerRepository extends JpaRepository<Buyer, Long> {
    Optional<Buyer> findByEmail(String email);

    boolean existsByEmail(String email);

    Page<Buyer> findByStatus(BuyerStatus status, Pageable pageable);
}