// ── MarketPriceRepository.java ────────────────────────────────────
package com.kilimochain.api.repository;

import com.kilimochain.api.entity.MarketPrice;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MarketPriceRepository extends JpaRepository<MarketPrice, Long> {
    List<MarketPrice> findByCounty(String county);

    List<MarketPrice> findByCropNameContainingIgnoreCase(String cropName);

    List<MarketPrice> findByCountyAndCropNameIgnoreCase(String county, String cropName);
}