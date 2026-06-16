package com.kilimochain.api.repository;

import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.entity.BuyerRequest.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BuyerRequestRepository extends JpaRepository<BuyerRequest, Long> {
    List<BuyerRequest> findByBuyerId(Long buyerId);

    List<BuyerRequest> findByHarvestId(Long harvestId);

    List<BuyerRequest> findByStatus(RequestStatus status);

    boolean existsByBuyerIdAndHarvestIdAndStatus(Long buyerId, Long harvestId, RequestStatus status);

    long countByStatus(RequestStatus status);

    @Query("SELECT h.cropName, COUNT(br) FROM BuyerRequest br JOIN br.harvest h GROUP BY h.cropName ORDER BY COUNT(br) DESC")
    List<Object[]> countRequestsByCropName();
}
