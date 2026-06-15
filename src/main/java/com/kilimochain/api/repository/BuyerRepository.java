// ── BuyerRepository.java ──────────────────────────────────────────
package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Buyer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface BuyerRepository extends JpaRepository<Buyer, Long> {
    Optional<Buyer> findByEmail(String email);

    boolean existsByEmail(String email);
}