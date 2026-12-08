// ── MarketPriceController.java ────────────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.MarketPrice;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.dto.CreateMarketPriceDTO;
import com.kilimochain.api.service.MarketPriceService;
import com.kilimochain.api.service.AdminActivityLogService;
import com.kilimochain.api.enums.AdminActivityType;
import com.kilimochain.api.repository.AdminRepository;
import com.kilimochain.api.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/market-prices")
@RequiredArgsConstructor
@Slf4j
public class MarketPriceController {

    private final MarketPriceService marketPriceService;
    private final AdminRepository adminRepository;
    private final AdminActivityLogService adminActivityLogService;

    @PostMapping
    public ResponseEntity<MarketPrice> create(@Valid @RequestBody CreateMarketPriceDTO dto) {
        log.info("POST /api/market-prices - crop: {}", dto.getCropName());
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found: " + email));
        MarketPrice saved = marketPriceService.savePrice(dto, admin);
        adminActivityLogService.logActivity(email, AdminActivityType.MARKET_PRICE_CREATED,
                "Market price created for " + dto.getCropName() + " at KES " + dto.getPricePerKg(),
                "MarketPrice", saved.getId(), null);
        return ResponseEntity.ok(saved);
    }

    @GetMapping
    public ResponseEntity<List<MarketPrice>> getAll() {
        log.info("GET /api/market-prices");
        return ResponseEntity.ok(marketPriceService.getAllPrices());
    }

    @GetMapping("/paginated")
    public ResponseEntity<PaginatedResponse<MarketPrice>> getAllPaginated(
            @PageableDefault(size = 10, page = 0, sort = "updatedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/market-prices/paginated - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(marketPriceService.getAllPricesPaginated(pageable));
    }

    @GetMapping("/county/{county}")
    public ResponseEntity<List<MarketPrice>> getByCounty(@PathVariable String county) {
        log.info("GET /api/market-prices/county/{}", county);
        return ResponseEntity.ok(marketPriceService.getPricesByCounty(county));
    }

    @GetMapping("/county/{county}/paginated")
    public ResponseEntity<PaginatedResponse<MarketPrice>> getByCountyPaginated(
            @PathVariable String county,
            @PageableDefault(size = 10, page = 0, sort = "updatedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/market-prices/county/{}/paginated - page: {}, size: {}", county, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(marketPriceService.getPricesByCountyPaginated(county, pageable));
    }

    @GetMapping("/search/paginated")
    public ResponseEntity<PaginatedResponse<MarketPrice>> searchPaginated(
            @RequestParam String crop,
            @PageableDefault(size = 10, page = 0, sort = "updatedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/market-prices/search/paginated?crop={} - page: {}, size: {}", crop, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(marketPriceService.searchByCropPaginated(crop, pageable));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MarketPrice> update(@PathVariable Long id, @Valid @RequestBody CreateMarketPriceDTO dto) {
        log.info("PUT /api/market-prices/{}", id);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin admin = adminRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Admin not found: " + email));
        MarketPrice updated = marketPriceService.updatePrice(id, dto, admin);
        adminActivityLogService.logActivity(email, AdminActivityType.MARKET_PRICE_UPDATED,
                "Market price updated for " + dto.getCropName() + " to KES " + dto.getPricePerKg(),
                "MarketPrice", id, null);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.info("DELETE /api/market-prices/{}", id);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        marketPriceService.deletePrice(id);
        adminActivityLogService.logActivity(email, AdminActivityType.MARKET_PRICE_DELETED,
                "Market price deleted for ID: " + id,
                "MarketPrice", id, null);
        return ResponseEntity.noContent().build();
    }
}
