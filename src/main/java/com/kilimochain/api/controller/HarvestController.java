// ── HarvestController.java ────────────────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.Harvest;
import com.kilimochain.api.service.HarvestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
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

    @GetMapping("/paginated")
    @Transactional(readOnly = true)
    public ResponseEntity<PaginatedResponse<Harvest>> getAvailablePaginated(
            @PageableDefault(size = 10, page = 0, sort = "listedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/harvests/paginated - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(harvestService.getAvailableHarvestsPaginated(pageable));
    }

    @GetMapping("/county/{county}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> getByCounty(@PathVariable String county) {
        log.info("GET /api/harvests/county/{}", county);
        return ResponseEntity.ok(harvestService.getHarvestsByCounty(county));
    }

    @GetMapping("/county/{county}/paginated")
    @Transactional(readOnly = true)
    public ResponseEntity<PaginatedResponse<Harvest>> getByCountyPaginated(
            @PathVariable String county,
            @PageableDefault(size = 10, page = 0, sort = "listedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/harvests/county/{}/paginated - page: {}, size: {}", county, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(harvestService.getHarvestsByCountyPaginated(county, pageable));
    }

    @GetMapping("/search")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> search(@RequestParam String crop) {
        log.info("GET /api/harvests/search?crop={}", crop);
        return ResponseEntity.ok(harvestService.searchByCrop(crop));
    }

    @GetMapping("/search/paginated")
    @Transactional(readOnly = true)
    public ResponseEntity<PaginatedResponse<Harvest>> searchPaginated(
            @RequestParam String crop,
            @PageableDefault(size = 10, page = 0, sort = "listedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/harvests/search/paginated?crop={} - page: {}, size: {}", crop, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(harvestService.searchByCropPaginated(crop, pageable));
    }

    @GetMapping("/farmer/{farmerId}")
    @Transactional(readOnly = true)
    public ResponseEntity<List<Harvest>> getByFarmer(@PathVariable Long farmerId) {
        log.info("GET /api/harvests/farmer/{}", farmerId);
        return ResponseEntity.ok(harvestService.getHarvestsByFarmer(farmerId));
    }

    @GetMapping("/farmer/{farmerId}/paginated")
    @Transactional(readOnly = true)
    public ResponseEntity<PaginatedResponse<Harvest>> getByFarmerPaginated(
            @PathVariable Long farmerId,
            @PageableDefault(size = 10, page = 0, sort = "listedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/harvests/farmer/{}/paginated - page: {}, size: {}", farmerId, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(harvestService.getHarvestsByFarmerPaginated(farmerId, pageable));
    }
}