// ── MarketPriceService.java ───────────────────────────────────────
package com.kilimochain.api.service;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.MarketPrice;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.dto.CreateMarketPriceDTO;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.repository.MarketPriceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Validated
public class MarketPriceService {

    private final MarketPriceRepository marketPriceRepository;

    @CacheEvict(value = "marketPrices", allEntries = true)
    public MarketPrice savePrice(@Valid CreateMarketPriceDTO dto, Admin admin) {
        if (dto == null) {
            throw new InvalidRequestException("Market price data cannot be null");
        }
        if (admin == null) {
            throw new InvalidRequestException("Admin cannot be null");
        }

        MarketPrice price = new MarketPrice();
        price.setCropName(dto.getCropName());
        price.setCounty(dto.getCounty());
        price.setPricePerKg(dto.getPricePerKg());
        price.setUnit(dto.getUnit());
        price.setUpdatedBy(admin);

        log.info("Saving market price for: {} in {} by admin: {}",
                dto.getCropName(), dto.getCounty(), admin.getEmail());
        return marketPriceRepository.save(price);
    }

    public List<MarketPrice> getAllPrices() {
        return marketPriceRepository.findAll();
    }

    @Cacheable(value = "marketPrices", key = "'all:' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<MarketPrice> getAllPricesPaginated(Pageable pageable) {
        log.info("Fetching all market prices - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        Page<MarketPrice> page = marketPriceRepository.findAll(pageable);
        return mapPageToPaginatedResponse(page);
    }

    public List<MarketPrice> getPricesByCounty(String county) {
        return marketPriceRepository.findByCounty(county);
    }

    @Cacheable(value = "marketPrices", key = "'county:' + #county + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<MarketPrice> getPricesByCountyPaginated(String county, Pageable pageable) {
        log.info("Fetching market prices by county: {} - page: {}", county, pageable.getPageNumber());
        Page<MarketPrice> page = marketPriceRepository.findByCounty(county, pageable);
        return mapPageToPaginatedResponse(page);
    }

    public List<MarketPrice> searchByCrop(String cropName) {
        return marketPriceRepository.findByCropNameContainingIgnoreCase(cropName);
    }

    @Cacheable(value = "marketPrices", key = "'crop:' + #cropName + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<MarketPrice> searchByCropPaginated(String cropName, Pageable pageable) {
        log.info("Searching market prices by crop: {} - page: {}", cropName, pageable.getPageNumber());
        Page<MarketPrice> page = marketPriceRepository.findByCropNameContainingIgnoreCase(cropName, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @CacheEvict(value = "marketPrices", allEntries = true)
    public MarketPrice updatePrice(Long id, @Valid CreateMarketPriceDTO dto, Admin admin) {
        if (dto == null) {
            throw new InvalidRequestException("Market price data cannot be null");
        }
        if (admin == null) {
            throw new InvalidRequestException("Admin cannot be null");
        }

        return marketPriceRepository.findById(id).map(price -> {
            price.setPricePerKg(dto.getPricePerKg());
            price.setUnit(dto.getUnit());
            price.setCropName(dto.getCropName());
            price.setCounty(dto.getCounty());
            price.setUpdatedBy(admin);
            log.info("Updated market price ID: {} by admin: {}", id, admin.getEmail());
            return marketPriceRepository.save(price);
        }).orElseThrow(() -> new InvalidRequestException("Market price not found with id: " + id));
    }

    @CacheEvict(value = "marketPrices", allEntries = true)
    public void deletePrice(Long id) {
        marketPriceRepository.deleteById(id);
        log.info("Deleted market price ID: {}", id);
    }

    private PaginatedResponse<MarketPrice> mapPageToPaginatedResponse(Page<MarketPrice> page) {
        return new PaginatedResponse<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.hasNext(),
                page.hasPrevious()
        );
    }
}