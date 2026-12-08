package com.kilimochain.api.controller;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.enums.FarmerStatus;
import com.kilimochain.api.service.FarmerService;
import com.kilimochain.api.service.AdminActivityLogService;
import com.kilimochain.api.enums.AdminActivityType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/farmers")
@RequiredArgsConstructor
@Slf4j
public class FarmerController {

    private final FarmerService farmerService;
    private final AdminActivityLogService adminActivityLogService;
 
    @PostMapping("/register")
    public ResponseEntity<Farmer> register(@RequestBody Farmer farmer) {
        log.info("POST /api/farmers/register - phone: {}, idNumber: {}", farmer.getPhoneNumber(), farmer.getIdNumber());
        Farmer registered = farmerService.registerFarmer(farmer);
        adminActivityLogService.logActivity("system", AdminActivityType.FARMER_REGISTERED,
                "Farmer registered - ID: " + farmer.getIdNumber() + ", Phone: " + farmer.getPhoneNumber(),
                "Farmer", registered.getId(), null);
        return ResponseEntity.ok(registered);
    }
 
    @GetMapping
    public ResponseEntity<List<Farmer>> getAllFarmers() {
        log.info("GET /api/farmers");
        return ResponseEntity.ok(farmerService.getAllFarmers());
    }

    @GetMapping("/paginated")
    public ResponseEntity<PaginatedResponse<Farmer>> getAllFarmersPaginated(
            @PageableDefault(size = 10, page = 0, sort = "registeredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/farmers/paginated - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(farmerService.getAllFarmersPaginated(pageable));
    }

    @GetMapping("/status/{status}/paginated")
    public ResponseEntity<PaginatedResponse<Farmer>> getFarmersByStatusPaginated(
            @PathVariable FarmerStatus status,
            @PageableDefault(size = 10, page = 0, sort = "registeredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/farmers/status/{}/paginated - page: {}, size: {}", status, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(farmerService.getFarmersByStatusPaginated(status, pageable));
    }

    @GetMapping("/county/{county}/paginated")
    public ResponseEntity<PaginatedResponse<Farmer>> getFarmersByCountyPaginated(
            @PathVariable String county,
            @PageableDefault(size = 10, page = 0, sort = "registeredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/farmers/county/{}/paginated - page: {}, size: {}", county, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(farmerService.getFarmersByCountyPaginated(county, pageable));
    }

    @GetMapping("/verified/{isVerified}/paginated")
    public ResponseEntity<PaginatedResponse<Farmer>> getFarmersByVerificationPaginated(
            @PathVariable boolean isVerified,
            @PageableDefault(size = 10, page = 0, sort = "registeredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/farmers/verified/{}/paginated - page: {}, size: {}", isVerified, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(farmerService.getFarmersByVerificationStatusPaginated(isVerified, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Farmer> getFarmerById(@PathVariable Long id) {
        log.info("GET /api/farmers/{}", id);
        return farmerService.getFarmerById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/phone/{phoneNumber}")
    public ResponseEntity<Farmer> getFarmerByPhone(@PathVariable String phoneNumber) {
        log.info("GET /api/farmers/phone/{}", phoneNumber);
        return farmerService.getFarmerByPhone(phoneNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<Farmer> updateFarmer(@PathVariable Long id, @RequestBody Farmer farmer) {
        log.info("PUT /api/farmers/{}", id);
        return ResponseEntity.ok(farmerService.updateFarmer(id, farmer));
    }
}