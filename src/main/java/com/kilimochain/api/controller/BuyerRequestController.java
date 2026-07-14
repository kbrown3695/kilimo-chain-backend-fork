package com.kilimochain.api.controller;

import com.kilimochain.api.dto.CreateBuyerRequestDTO;
import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.enums.BuyerRequestStatus;
import com.kilimochain.api.exception.ResourceNotFoundException;
import com.kilimochain.api.repository.BuyerRepository;
import com.kilimochain.api.repository.HarvestRepository;
import com.kilimochain.api.service.BuyerRequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/buyer-requests")
@RequiredArgsConstructor
@Slf4j
public class BuyerRequestController {

    private final BuyerRequestService buyerRequestService;
    private final BuyerRepository buyerRepository;
    private final HarvestRepository harvestRepository;

    @PostMapping
    public ResponseEntity<BuyerRequest> create(@RequestBody CreateBuyerRequestDTO dto) {
        log.info("POST /api/buyer-requests");
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        var buyer = buyerRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Buyer not found: " + email));
        var harvest = harvestRepository.findById(dto.getHarvestId())
                .orElseThrow(() -> new ResourceNotFoundException("Harvest not found: " + dto.getHarvestId()));

        BuyerRequest request = new BuyerRequest();
        request.setBuyer(buyer);
        request.setHarvest(harvest);
        request.setQuantityRequested(dto.getQuantityRequested());

        return ResponseEntity.ok(buyerRequestService.createRequest(request));
    }

    @GetMapping("/buyer/{buyerId}")
    public ResponseEntity<List<BuyerRequest>> getByBuyer(@PathVariable Long buyerId) {
        log.info("GET /api/buyer-requests/buyer/{}", buyerId);
        return ResponseEntity.ok(buyerRequestService.getRequestsByBuyer(buyerId));
    }

    @GetMapping("/harvest/{harvestId}")
    public ResponseEntity<List<BuyerRequest>> getByHarvest(@PathVariable Long harvestId) {
        log.info("GET /api/buyer-requests/harvest/{}", harvestId);
        return ResponseEntity.ok(buyerRequestService.getRequestsByHarvest(harvestId));
    }

    @GetMapping("/status/{status}")
    public ResponseEntity<List<BuyerRequest>> getByStatus(@PathVariable BuyerRequestStatus status) {
        log.info("GET /api/buyer-requests/status/{}", status);
        return ResponseEntity.ok(buyerRequestService.getRequestsByStatus(status));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BuyerRequest> getById(@PathVariable Long id) {
        log.info("GET /api/buyer-requests/{}", id);
        return buyerRequestService.getRequestById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BuyerRequest> cancel(@PathVariable Long id) {
        log.info("PUT /api/buyer-requests/{}/cancel", id);
        return ResponseEntity.ok(buyerRequestService.cancelRequest(id));
    }

    @PutMapping("/{id}/paid")
    public ResponseEntity<BuyerRequest> markPaid(@PathVariable Long id) {
        log.info("PUT /api/buyer-requests/{}/paid", id);
        return ResponseEntity.ok(buyerRequestService.markAsPaid(id));
    }
}