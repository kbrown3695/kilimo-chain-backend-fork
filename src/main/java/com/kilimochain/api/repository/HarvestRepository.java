package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.entity.Harvest.HarvestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HarvestRepository extends JpaRepository<Harvest, Long> {
    List<Harvest> findByStatus(HarvestStatus status);

    List<Harvest> findByCountyAndStatus(String county, HarvestStatus status);

    List<Harvest> findByCropNameContainingIgnoreCaseAndStatus(String cropName, HarvestStatus status);

    List<Harvest> findByFarmerId(Long farmerId);

    long countByStatus(String status);

    @Query("SELECT h.county, COUNT(h) FROM Harvest h WHERE h.status = 'AVAILABLE' GROUP BY h.county ORDER BY COUNT(h) DESC")
    List<Object[]> countAvailableByCounty();

    @Query("SELECT h.cropName, COUNT(h) FROM Harvest h WHERE h.status = 'AVAILABLE' GROUP BY h.cropName ORDER BY COUNT(h) DESC")
    List<Object[]> countAvailableByCropName();

    @Query("SELECT h FROM Harvest h JOIN FETCH h.farmer WHERE h.id = :id")
    Optional<Harvest> findByIdWithFarmer(@Param("id") Long id);
}
