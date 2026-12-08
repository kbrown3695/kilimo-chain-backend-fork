package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.enums.FarmerStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface FarmerRepository extends JpaRepository<Farmer, Long> {
    Optional<Farmer> findByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumber(String phoneNumber);

    Page<Farmer> findByStatus(FarmerStatus status, Pageable pageable);

    Page<Farmer> findByCounty(String county, Pageable pageable);

    Page<Farmer> findByIsVerified(boolean isVerified, Pageable pageable);

    @Query("SELECT f.county, COUNT(f) FROM Farmer f GROUP BY f.county ORDER BY COUNT(f) DESC")
    List<Object[]> countByCounty();

    long countByIsVerified(boolean isVerified);

    @Query("SELECT COUNT(DISTINCT h.farmer.id) FROM Harvest h WHERE YEAR(h.listedAt) = YEAR(CURRENT_DATE) AND MONTH(h.listedAt) = MONTH(CURRENT_DATE)")
    long countFarmersWithHarvestsThisMonth();
}
