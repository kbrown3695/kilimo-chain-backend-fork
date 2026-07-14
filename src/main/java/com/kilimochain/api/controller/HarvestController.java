// ── HarvestController.java ────────────────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.service.HarvestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/harvests")
@RequiredArgsConstructor
@Slf4j
public class HarvestController {

    private final HarvestService harvestService;

    @PostMapping
    public ResponseEntity<Harvest> addHarvest(@RequestBody Harvest harvest) {
        log.info("POST /api/harvests - crop: {}", harvest.getCropName());
        return ResponseEntity.ok(harvestService.addHarvest(harvest));
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> getAvailable() {
        log.info("GET /api/harvests");
        return ResponseEntity.ok(harvestService.getAvailableHarvests());
    }

    @GetMapping("/county/{county}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> getByCounty(@PathVariable String county) {
        log.info("GET /api/harvests/county/{}", county);
        return ResponseEntity.ok(harvestService.getHarvestsByCounty(county));
    }

    @GetMapping("/search")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> search(@RequestParam String crop) {
        log.info("GET /api/harvests/search?crop={}", crop);
        return ResponseEntity.ok(harvestService.searchByCrop(crop));
    }

    @GetMapping("/farmer/{farmerId}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> getByFarmer(@PathVariable Long farmerId) {
        log.info("GET /api/harvests/farmer/{}", farmerId);
        return ResponseEntity.ok(harvestService.getHarvestsByFarmer(farmerId));
    }
}