package com.kilimochain.api.service;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.enums.FarmerStatus;
import com.kilimochain.api.repository.FarmerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class FarmerService {

    private final FarmerRepository farmerRepository;

    @CacheEvict(value = "farmers", allEntries = true)
    public Farmer registerFarmer(Farmer farmer) {
        if (farmerRepository.existsByPhoneNumber(farmer.getPhoneNumber())) {
            throw new RuntimeException("Farmer with phone number " + farmer.getPhoneNumber() + " already exists");
        }
        log.info("Registering new farmer: {}", farmer.getPhoneNumber());
        return farmerRepository.save(farmer);
    }

    public List<Farmer> getAllFarmers() {
        return farmerRepository.findAll();
    }

    @Cacheable(value = "farmers", key = "'all:' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Farmer> getAllFarmersPaginated(Pageable pageable) {
        log.info("Fetching all farmers - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        Page<Farmer> page = farmerRepository.findAll(pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Cacheable(value = "farmers", key = "'status:' + #status + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Farmer> getFarmersByStatusPaginated(FarmerStatus status, Pageable pageable) {
        log.info("Fetching farmers by status: {} - page: {}", status, pageable.getPageNumber());
        Page<Farmer> page = farmerRepository.findByStatus(status, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Cacheable(value = "farmers", key = "'county:' + #county + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Farmer> getFarmersByCountyPaginated(String county, Pageable pageable) {
        log.info("Fetching farmers by county: {} - page: {}", county, pageable.getPageNumber());
        Page<Farmer> page = farmerRepository.findByCounty(county, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Cacheable(value = "farmers", key = "'verified:' + #isVerified + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Farmer> getFarmersByVerificationStatusPaginated(boolean isVerified, Pageable pageable) {
        log.info("Fetching farmers by verification status: {} - page: {}", isVerified, pageable.getPageNumber());
        Page<Farmer> page = farmerRepository.findByIsVerified(isVerified, pageable);
        return mapPageToPaginatedResponse(page);
    }

    public Optional<Farmer> getFarmerById(Long id) {
        return farmerRepository.findById(id);
    }

    public Optional<Farmer> getFarmerByPhone(String phoneNumber) {
        return farmerRepository.findByPhoneNumber(phoneNumber);
    }

    @CacheEvict(value = "farmers", allEntries = true)
    public Farmer updateFarmer(Long id, Farmer updated) {
        return farmerRepository.findById(id).map(farmer -> {
            farmer.setName(updated.getName());
            farmer.setCounty(updated.getCounty());
            farmer.setLocation(updated.getLocation());
            farmer.setStatus(updated.getStatus());
            log.info("Updated farmer ID: {}", id);
            return farmerRepository.save(farmer);
        }).orElseThrow(() -> new RuntimeException("Farmer not found with id: " + id));
    }

    @CacheEvict(value = "farmers", allEntries = true)
    public Farmer updateStatus(Long id, FarmerStatus status) {
        return farmerRepository.findById(id).map(farmer -> {
            farmer.setStatus(status);
            log.info("Admin updated farmer ID: {} status to: {}", id, status);
            return farmerRepository.save(farmer);
        }).orElseThrow(() -> new RuntimeException("Farmer not found with id: " + id));
    }

    @CacheEvict(value = "farmers", allEntries = true)
    public Farmer verifyFarmer(Long id) {
        return farmerRepository.findById(id).map(farmer -> {
            farmer.setIsVerified(true);
            farmer.setStatus(FarmerStatus.ACTIVE);
            log.info("Farmer ID: {} verified by admin", id);
            return farmerRepository.save(farmer);
        }).orElseThrow(() -> new RuntimeException("Farmer not found with id: " + id));
    }

    private PaginatedResponse<Farmer> mapPageToPaginatedResponse(Page<Farmer> page) {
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
