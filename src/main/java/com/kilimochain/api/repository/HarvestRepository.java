package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.enums.HarvestStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Optional;

public interface HarvestRepository extends JpaRepository<Harvest, Long> {
    List<Harvest> findByStatus(HarvestStatus status);

    List<Harvest> findByCountyAndStatus(String county, HarvestStatus status);

    List<Harvest> findByCropNameContainingIgnoreCaseAndStatus(String cropName, HarvestStatus status);

    List<Harvest> findByFarmerId(Long farmerId);

    long countByStatus(HarvestStatus status);

    Page<Harvest> findByStatus(HarvestStatus status, Pageable pageable);

    Page<Harvest> findByCountyAndStatus(String county, HarvestStatus status, Pageable pageable);

    Page<Harvest> findByCropNameContainingIgnoreCaseAndStatus(String cropName, HarvestStatus status, Pageable pageable);

    Page<Harvest> findByFarmerId(Long farmerId, Pageable pageable);

    @Query("SELECT h.county, COUNT(h) FROM Harvest h WHERE h.status = 'AVAILABLE' GROUP BY h.county ORDER BY COUNT(h) DESC")
    List<Object[]> countAvailableByCounty();

    @Query("SELECT h.cropName, COUNT(h) FROM Harvest h WHERE h.status = 'AVAILABLE' GROUP BY h.cropName ORDER BY COUNT(h) DESC")
    List<Object[]> countAvailableByCropName();

    @Query("SELECT h FROM Harvest h JOIN FETCH h.farmer WHERE h.id = :id")
    Optional<Harvest> findByIdWithFarmer(@Param("id") Long id);

    @Modifying
    @Transactional
    @Query("UPDATE Harvest h SET h.status = :status WHERE h.id = :id")
    void updateStatus(@Param("id") Long id, @Param("status") HarvestStatus status);

    @Query("SELECT h.cropName, AVG(h.pricePerUnit) FROM Harvest h GROUP BY h.cropName ORDER BY AVG(h.pricePerUnit) DESC")
    List<Object[]> getAveragePriceByTopCrops();
}
