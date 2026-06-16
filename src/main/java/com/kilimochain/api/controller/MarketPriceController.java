// ── MarketPriceController.java ────────────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.entity.MarketPrice;
import com.kilimochain.api.service.MarketPriceService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/market-prices")
@RequiredArgsConstructor
@Slf4j
public class MarketPriceController {

    private final MarketPriceService marketPriceService;

    @PostMapping
    public ResponseEntity<MarketPrice> create(@RequestBody MarketPrice price) {
        log.info("POST /api/market-prices - crop: {}", price.getCropName());
        return ResponseEntity.ok(marketPriceService.savePrice(price));
    }

    @GetMapping
    public ResponseEntity<List<MarketPrice>> getAll() {
        log.info("GET /api/market-prices");
        return ResponseEntity.ok(marketPriceService.getAllPrices());
    }

    @GetMapping("/county/{county}")
    public ResponseEntity<List<MarketPrice>> getByCounty(@PathVariable String county) {
        log.info("GET /api/market-prices/county/{}", county);
        return ResponseEntity.ok(marketPriceService.getPricesByCounty(county));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MarketPrice> update(@PathVariable Long id, @RequestBody MarketPrice price) {
        log.info("PUT /api/market-prices/{}", id);
        return ResponseEntity.ok(marketPriceService.updatePrice(id, price));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        log.info("DELETE /api/market-prices/{}", id);
        marketPriceService.deletePrice(id);
        return ResponseEntity.noContent().build();
    }
}
