package com.kilimochain.api.controller;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.service.BuyerService;
import com.kilimochain.api.enums.BuyerStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/buyers")
@RequiredArgsConstructor
@Slf4j
public class BuyerController {

    private final BuyerService buyerService;

    @GetMapping
    public ResponseEntity<List<Buyer>> getAllBuyers() {
        log.info("GET /api/buyers");
        return ResponseEntity.ok(buyerService.getAllBuyers());
    }

    @GetMapping("/paginated")
    public ResponseEntity<PaginatedResponse<Buyer>> getAllBuyersPaginated(
            @PageableDefault(size = 10, page = 0, sort = "registeredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/buyers/paginated - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(buyerService.getAllBuyersPaginated(pageable));
    }

    @GetMapping("/status/{status}/paginated")
    public ResponseEntity<PaginatedResponse<Buyer>> getBuyersByStatusPaginated(
            @PathVariable BuyerStatus status,
            @PageableDefault(size = 10, page = 0, sort = "registeredAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        log.info("GET /api/buyers/status/{}/paginated - page: {}, size: {}", status, pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(buyerService.getBuyersByStatusPaginated(status, pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Buyer> getBuyerById(@PathVariable Long id) {
        log.info("GET /api/buyers/{}", id);
        return buyerService.getBuyerById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/email/{email}")
    public ResponseEntity<Buyer> getBuyerByEmail(@PathVariable String email) {
        log.info("GET /api/buyers/email/{}", email);
        return buyerService.getBuyerByEmail(email)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/register")
    public ResponseEntity<Buyer> register(@RequestBody Buyer buyer) {
        log.info("POST /api/buyers/register - email: {}, company: {}", buyer.getEmail(), buyer.getCompanyName());
        Buyer registered = buyerService.registerBuyer(buyer);
        return ResponseEntity.ok(registered);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<Buyer> updateStatus(@PathVariable Long id, @RequestParam BuyerStatus status) {
        log.info("PUT /api/buyers/{}/status - status: {}", id, status);
        return ResponseEntity.ok(buyerService.updateStatus(id, status));
    }
}
