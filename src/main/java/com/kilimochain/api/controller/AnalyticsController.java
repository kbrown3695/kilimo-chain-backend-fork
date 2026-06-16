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
}
