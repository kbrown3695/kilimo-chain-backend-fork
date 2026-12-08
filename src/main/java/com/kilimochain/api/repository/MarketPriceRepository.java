// ── MarketPriceRepository.java ────────────────────────────────────
package com.kilimochain.api.repository;

import com.kilimochain.api.entity.MarketPrice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, Long> {
    List<MarketPrice> findByCounty(String county);

    List<MarketPrice> findByCropNameContainingIgnoreCase(String cropName);

    List<MarketPrice> findByCountyAndCropNameIgnoreCase(String county, String cropName);

    Page<MarketPrice> findByCounty(String county, Pageable pageable);

    Page<MarketPrice> findByCropNameContainingIgnoreCase(String cropName, Pageable pageable);
}