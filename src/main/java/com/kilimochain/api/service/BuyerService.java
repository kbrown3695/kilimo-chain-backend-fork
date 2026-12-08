package com.kilimochain.api.service;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.enums.BuyerStatus;
import com.kilimochain.api.repository.BuyerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BuyerService {

    private final BuyerRepository buyerRepository;
    private final PasswordEncoder passwordEncoder;

    @CacheEvict(value = "buyers", allEntries = true)
    public Buyer registerBuyer(Buyer buyer) {
        if (buyerRepository.existsByEmail(buyer.getEmail())) {
            throw new RuntimeException("Email already registered: " + buyer.getEmail());
        }
        buyer.setPassword(passwordEncoder.encode(buyer.getPassword()));
        log.info("Registering new buyer: {}", buyer.getEmail());
        return buyerRepository.save(buyer);
    }

    public Optional<Buyer> getBuyerByEmail(String email) {
        return buyerRepository.findByEmail(email);
    }

    public Optional<Buyer> getBuyerById(Long id) {
        return buyerRepository.findById(id);
    }

    public List<Buyer> getAllBuyers() {
        return buyerRepository.findAll();
    }

    @Cacheable(value = "buyers", key = "'all:' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Buyer> getAllBuyersPaginated(Pageable pageable) {
        log.info("Fetching all buyers - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        Page<Buyer> page = buyerRepository.findAll(pageable);
        return mapPageToPaginatedResponse(page);
    }

    @Cacheable(value = "buyers", key = "'status:' + #status + ':' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Buyer> getBuyersByStatusPaginated(BuyerStatus status, Pageable pageable) {
        log.info("Fetching buyers by status: {} - page: {}", status, pageable.getPageNumber());
        Page<Buyer> page = buyerRepository.findByStatus(status, pageable);
        return mapPageToPaginatedResponse(page);
    }

    @CacheEvict(value = "buyers", allEntries = true)
    public Buyer updateStatus(Long id, BuyerStatus status) {
        return buyerRepository.findById(id).map(buyer -> {
            buyer.setStatus(status);
            log.info("Admin updated buyer ID: {} status to: {}", id, status);
            return buyerRepository.save(buyer);
        }).orElseThrow(() -> new RuntimeException("Buyer not found with id: " + id));
    }

    @CacheEvict(value = "buyers", allEntries = true)
    public Buyer changePassword(Long id, String currentPassword, String newPassword) {
        return buyerRepository.findById(id).map(buyer -> {
            if (!passwordEncoder.matches(currentPassword, buyer.getPassword())) {
                throw new RuntimeException("Current password is incorrect");
            }
            if (newPassword == null || newPassword.trim().isEmpty()) {
                throw new RuntimeException("New password cannot be empty");
            }
            buyer.setPassword(passwordEncoder.encode(newPassword));
            log.info("Password changed for buyer ID: {}", id);
            return buyerRepository.save(buyer);
        }).orElseThrow(() -> new RuntimeException("Buyer not found with id: " + id));
    }

    private PaginatedResponse<Buyer> mapPageToPaginatedResponse(Page<Buyer> page) {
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
