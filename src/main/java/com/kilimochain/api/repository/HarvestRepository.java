// ── HarvestRepository.java ────────────────────────────────────────
package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.entity.Harvest.HarvestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface HarvestRepository extends JpaRepository<Harvest, Long> {
    List<Harvest> findByStatus(HarvestStatus status);

    List<Harvest> findByCountyAndStatus(String county, HarvestStatus status);

    List<Harvest> findByCropNameContainingIgnoreCaseAndStatus(String cropName, HarvestStatus status);

    List<Harvest> findByFarmerId(Long farmerId);
}