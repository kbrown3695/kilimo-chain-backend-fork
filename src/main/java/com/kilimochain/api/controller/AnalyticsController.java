package com.kilimochain.api.controller;

import com.kilimochain.api.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/analytics")
@RequiredArgsConstructor
@Slf4j
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        log.info("GET /api/admin/analytics/summary");
        return ResponseEntity.ok(analyticsService.getSummary());
    }

    @GetMapping("/farmers-by-county")
    public ResponseEntity<Map<String, Long>> farmersByCounty() {
        log.info("GET /api/admin/analytics/farmers-by-county");
        return ResponseEntity.ok(analyticsService.getFarmersByCounty());
    }

    @GetMapping("/crop-demand")
    public ResponseEntity<Map<String, Long>> cropDemand() {
        log.info("GET /api/admin/analytics/crop-demand");
        return ResponseEntity.ok(analyticsService.getCropDemand());
    }

    @GetMapping("/harvests-by-county")
    public ResponseEntity<Map<String, Long>> harvestsByCounty() {
        log.info("GET /api/admin/analytics/harvests-by-county");
        return ResponseEntity.ok(analyticsService.getHarvestsByCounty());
    }

    @GetMapping("/available-crops")
    public ResponseEntity<Map<String, Long>> availableCrops() {
        log.info("GET /api/admin/analytics/available-crops");
        return ResponseEntity.ok(analyticsService.getAvailableCrops());
    }

    @GetMapping("/revenue")
    public ResponseEntity<Map<String, Object>> revenue() {
        log.info("GET /api/admin/analytics/revenue");
        return ResponseEntity.ok(analyticsService.getRevenueAnalytics());
    }

    @GetMapping("/supply-demand-gap")
    public ResponseEntity<Map<String, Object>> supplyDemandGap() {
        log.info("GET /api/admin/analytics/supply-demand-gap");
        return ResponseEntity.ok(analyticsService.getSupplyDemandGap());
    }

    @GetMapping("/conversion-metrics")
    public ResponseEntity<Map<String, Object>> conversionMetrics() {
        log.info("GET /api/admin/analytics/conversion-metrics");
        return ResponseEntity.ok(analyticsService.getConversionMetrics());
    }

    @GetMapping("/active-users")
    public ResponseEntity<Map<String, Object>> activeUsers() {
        log.info("GET /api/admin/analytics/active-users");
        return ResponseEntity.ok(analyticsService.getActiveUsers());
    }

    @GetMapping("/harvest-performance")
    public ResponseEntity<Map<String, Object>> harvestPerformance() {
        log.info("GET /api/admin/analytics/harvest-performance");
        return ResponseEntity.ok(analyticsService.getHarvestPerformance());
    }

    @GetMapping("/crop-prices")
    public ResponseEntity<Map<String, Long>> cropPrices() {
        log.info("GET /api/admin/analytics/crop-prices");
        return ResponseEntity.ok(analyticsService.getPriceByTopCrops());
    }
}
