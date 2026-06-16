package com.kilimochain.api.service;

import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.entity.Buyer.BuyerStatus;
import com.kilimochain.api.repository.BuyerRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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

    public Buyer updateStatus(Long id, BuyerStatus status) {
        return buyerRepository.findById(id).map(buyer -> {
            buyer.setStatus(status);
            log.info("Admin updated buyer ID: {} status to: {}", id, status);
            return buyerRepository.save(buyer);
        }).orElseThrow(() -> new RuntimeException("Buyer not found with id: " + id));
    }
}
