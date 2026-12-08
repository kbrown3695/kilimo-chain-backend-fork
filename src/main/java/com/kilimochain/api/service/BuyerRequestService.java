package com.kilimochain.api.service;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.enums.BuyerRequestStatus;
import com.kilimochain.api.enums.HarvestStatus;
import com.kilimochain.api.exception.DuplicateResourceException;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.exception.ResourceNotFoundException;
import com.kilimochain.api.repository.BuyerRequestRepository;
import com.kilimochain.api.repository.HarvestRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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
    @CacheEvict(value = {"buyerRequests", "harvestRequests", "statusRequests"}, allEntries = true)
    public BuyerRequest createRequest(BuyerRequest request) {
        Long buyerId = request.getBuyer().getId();
        Long harvestId = request.getHarvest().getId();

        // Prevent duplicate pending requests
        if (buyerRequestRepository.existsByBuyerIdAndHarvestIdAndStatus(
                buyerId, harvestId, BuyerRequestStatus.PENDING)) {
            throw new DuplicateResourceException("You already have a pending request for this harvest");
        }

        // Calculate total amount
        var harvest = harvestRepository.findByIdWithFarmer(harvestId)
                .orElseThrow(() -> new ResourceNotFoundException("Harvest not found: " + harvestId));

        if (harvest.getStatus() == HarvestStatus.SOLD) {
            throw new InvalidRequestException("Harvest is no longer available");
        }

        // Check if requested quantity is available
        if (request.getQuantityRequested().compareTo(harvest.getAvailableQuantity()) > 0) {
            throw new InvalidRequestException("Requested quantity exceeds available quantity. Available: "
                + harvest.getAvailableQuantity() + " " + harvest.getUnit());
        }

        BigDecimal total = harvest.getPricePerUnit()
                .multiply(request.getQuantityRequested());
        request.setTotalAmount(total);
        request.setStatus(BuyerRequestStatus.PENDING);

        // Reserve the quantity
        harvest.setAvailableQuantity(harvest.getAvailableQuantity().subtract(request.getQuantityRequested()));
        harvestRepository.save(harvest);

        log.info("Buyer {} created request for harvest {} with quantity {}", buyerId, harvestId, request.getQuantityRequested());
        return buyerRequestRepository.save(request);
    }

    @Transactional(readOnly = true)
    public List<BuyerRequest> getRequestsByBuyer(Long buyerId) {
        return buyerRequestRepository.findByBuyerId(buyerId);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "buyerRequests", key = "#buyerId + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<BuyerRequest> getRequestsByBuyerPaginated(Long buyerId, Pageable pageable) {
        Page<BuyerRequest> page = buyerRequestRepository.findByBuyerId(buyerId, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Transactional(readOnly = true)
    public List<BuyerRequest> getRequestsByHarvest(Long harvestId) {
        return buyerRequestRepository.findByHarvestId(harvestId);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "harvestRequests", key = "#harvestId + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<BuyerRequest> getRequestsByHarvestPaginated(Long harvestId, Pageable pageable) {
        Page<BuyerRequest> page = buyerRequestRepository.findByHarvestId(harvestId, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Transactional(readOnly = true)
    public List<BuyerRequest> getRequestsByStatus(BuyerRequestStatus status) {
        return buyerRequestRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "statusRequests", key = "#status + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<BuyerRequest> getRequestsByStatusPaginated(BuyerRequestStatus status, Pageable pageable) {
        Page<BuyerRequest> page = buyerRequestRepository.findByStatus(status, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Transactional(readOnly = true)
    public Optional<BuyerRequest> getRequestById(Long id) {
        return buyerRequestRepository.findById(id);
    }

    @Transactional
    @CacheEvict(value = {"buyerRequests", "harvestRequests", "statusRequests"}, allEntries = true)
    public BuyerRequest cancelRequest(Long id) {
        return buyerRequestRepository.findById(id).map(req -> {
            if (req.getStatus() == BuyerRequestStatus.CANCELLED || req.getStatus() == BuyerRequestStatus.PAID) {
                throw new InvalidRequestException("Cannot cancel a " + req.getStatus() + " request");
            }

            req.setStatus(BuyerRequestStatus.CANCELLED);

            // Return quantity back to available
            var harvest = req.getHarvest();
            harvest.setAvailableQuantity(harvest.getAvailableQuantity().add(req.getQuantityRequested()));
            harvestRepository.save(harvest);

            log.info("Cancelled buyer request ID: {}, returned {} to available", id, req.getQuantityRequested());
            return buyerRequestRepository.save(req);
        }).orElseThrow(() -> new ResourceNotFoundException("Request not found: " + id));
    }

    @Transactional
    @CacheEvict(value = {"buyerRequests", "harvestRequests", "statusRequests"}, allEntries = true)
    public BuyerRequest markAsPaid(Long id) {
        return buyerRequestRepository.findById(id).map(req -> {
            if (req.getStatus() != BuyerRequestStatus.PENDING) {
                throw new InvalidRequestException("Only pending requests can be marked as paid");
            }

            req.setStatus(BuyerRequestStatus.PAID);

            // Only mark harvest as SOLD if all quantity is claimed
            var harvest = req.getHarvest();
            if (harvest.getAvailableQuantity().compareTo(BigDecimal.ZERO) == 0) {
                harvest.setStatus(HarvestStatus.SOLD);
            }
            harvestRepository.save(harvest);

            log.info("Marked buyer request ID: {} as PAID", id);
            return buyerRequestRepository.save(req);
        }).orElseThrow(() -> new ResourceNotFoundException("Request not found: " + id));
    }

    private PaginatedResponse<BuyerRequest> mapPageToPaginatedResponse(Page<BuyerRequest> page) {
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