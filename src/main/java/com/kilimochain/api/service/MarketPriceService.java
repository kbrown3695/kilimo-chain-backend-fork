// ── MarketPriceService.java ───────────────────────────────────────
package com.kilimochain.api.service;

import com.kilimochain.api.entity.MarketPrice;
import com.kilimochain.api.repository.MarketPriceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MarketPriceService {

    private final MarketPriceRepository marketPriceRepository;

    public MarketPrice savePrice(MarketPrice price) {
        log.info("Saving market price for: {} in {}", price.getCropName(), price.getCounty());
        return marketPriceRepository.save(price);
    }

    public List<MarketPrice> getAllPrices() {
        return marketPriceRepository.findAll();
    }

    public List<MarketPrice> getPricesByCounty(String county) {
        return marketPriceRepository.findByCounty(county);
    }

    public List<MarketPrice> searchByCrop(String cropName) {
        return marketPriceRepository.findByCropNameContainingIgnoreCase(cropName);
    }

    public MarketPrice updatePrice(Long id, MarketPrice updated) {
        return marketPriceRepository.findById(id).map(price -> {
            price.setPricePerKg(updated.getPricePerKg());
            price.setUnit(updated.getUnit());
            price.setUpdatedBy(updated.getUpdatedBy());
            log.info("Updated market price ID: {}", id);
            return marketPriceRepository.save(price);
        }).orElseThrow(() -> new RuntimeException("Market price not found with id: " + id));
    }

    public void deletePrice(Long id) {
        marketPriceRepository.deleteById(id);
        log.info("Deleted market price ID: {}", id);
    }
}