package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Farmer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FarmerRepository extends JpaRepository<Farmer, Long> {
    Optional<Farmer> findByPhoneNumber(String phoneNumber);

    boolean existsByPhoneNumber(String phoneNumber);

    @Query("SELECT f.county, COUNT(f) FROM Farmer f GROUP BY f.county ORDER BY COUNT(f) DESC")
    List<Object[]> countByCounty();
}
