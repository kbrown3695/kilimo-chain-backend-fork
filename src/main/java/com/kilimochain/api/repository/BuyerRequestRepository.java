package com.kilimochain.api.repository;

import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.enums.BuyerRequestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface BuyerRequestRepository extends JpaRepository<BuyerRequest, Long> {
    List<BuyerRequest> findByBuyerId(Long buyerId);

    Page<BuyerRequest> findByBuyerId(Long buyerId, Pageable pageable);

    List<BuyerRequest> findByHarvestId(Long harvestId);

    Page<BuyerRequest> findByHarvestId(Long harvestId, Pageable pageable);

    List<BuyerRequest> findByStatus(BuyerRequestStatus status);

    Page<BuyerRequest> findByStatus(BuyerRequestStatus status, Pageable pageable);

    boolean existsByBuyerIdAndHarvestIdAndStatus(Long buyerId, Long harvestId, BuyerRequestStatus status);

    long countByStatus(BuyerRequestStatus status);

    @Query("SELECT h.cropName, COUNT(br) FROM BuyerRequest br JOIN br.harvest h GROUP BY h.cropName ORDER BY COUNT(br) DESC")
    List<Object[]> countRequestsByCropName();

    @Query("SELECT COUNT(DISTINCT br.buyer.id) FROM BuyerRequest br WHERE YEAR(br.requestedAt) = YEAR(CURRENT_DATE) AND MONTH(br.requestedAt) = MONTH(CURRENT_DATE)")
    long countActiveBuyersThisMonth();
}
