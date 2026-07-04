package com.kilimochain.api.service;

import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.enums.BuyerRequestStatus;
import com.kilimochain.api.enums.HarvestStatus;
import com.kilimochain.api.repository.BuyerRequestRepository;
import com.kilimochain.api.repository.HarvestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BuyerRequestService {

    private final BuyerRequestRepository buyerRequestRepository;
    private final HarvestRepository harvestRepository;

    @Transactional
    public BuyerRequest createRequest(BuyerRequest request) {
        Long buyerId = request.getBuyer().getId();
        Long harvestId = request.getHarvest().getId();

        // Prevent duplicate pending requests
        if (buyerRequestRepository.existsByBuyerIdAndHarvestIdAndStatus(
                buyerId, harvestId, BuyerRequestStatus.PENDING)) {
            throw new RuntimeException("You already have a pending request for this harvest");
        }

        // Calculate total amount
        var harvest = harvestRepository.findById(harvestId)
                .orElseThrow(() -> new RuntimeException("Harvest not found: " + harvestId));

        if (harvest.getStatus() != HarvestStatus.AVAILABLE) {
            throw new RuntimeException("Harvest is no longer available");
        }

        BigDecimal total = harvest.getPricePerUnit()
                .multiply(request.getQuantityRequested());
        request.setTotalAmount(total);
        request.setStatus(BuyerRequestStatus.PENDING);

        // Mark harvest as REQUESTED
        harvest.setStatus(HarvestStatus.REQUESTED);
        harvestRepository.save(harvest);

        log.info("Buyer {} created request for harvest {}", buyerId, harvestId);
        return buyerRequestRepository.save(request);
    }

    public List<BuyerRequest> getRequestsByBuyer(Long buyerId) {
        return buyerRequestRepository.findByBuyerId(buyerId);
    }

    public List<BuyerRequest> getRequestsByHarvest(Long harvestId) {
        return buyerRequestRepository.findByHarvestId(harvestId);
    }

    public List<BuyerRequest> getRequestsByStatus(BuyerRequestStatus status) {
        return buyerRequestRepository.findByStatus(status);
    }

    public Optional<BuyerRequest> getRequestById(Long id) {
        return buyerRequestRepository.findById(id);
    }

    @Transactional
    public BuyerRequest cancelRequest(Long id) {
        return buyerRequestRepository.findById(id).map(req -> {
            req.setStatus(BuyerRequestStatus.CANCELLED);

            // Release harvest back to AVAILABLE
            var harvest = req.getHarvest();
            harvest.setStatus(HarvestStatus.AVAILABLE);
            harvestRepository.save(harvest);

            log.info("Cancelled buyer request ID: {}", id);
            return buyerRequestRepository.save(req);
        }).orElseThrow(() -> new RuntimeException("Request not found: " + id));
    }

    @Transactional
    public BuyerRequest markAsPaid(Long id) {
        return buyerRequestRepository.findById(id).map(req -> {
            req.setStatus(BuyerRequestStatus.PAID);

            // Mark harvest as SOLD
            var harvest = req.getHarvest();
            harvest.setStatus(HarvestStatus.SOLD);
            harvestRepository.save(harvest);

            log.info("Marked buyer request ID: {} as PAID, harvest marked SOLD", id);
            return buyerRequestRepository.save(req);
        }).orElseThrow(() -> new RuntimeException("Request not found: " + id));
    }
}