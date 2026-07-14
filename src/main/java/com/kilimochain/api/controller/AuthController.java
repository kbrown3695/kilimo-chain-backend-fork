// ── controller/AuthController.java ────────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.dto.AuthRequest;
import com.kilimochain.api.dto.AuthResponse;
import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.security.JwtUtil;
import com.kilimochain.api.service.BuyerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final BuyerService buyerService;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody Buyer buyer) {
        log.info("POST /api/auth/register - email: {}", buyer.getEmail());
        Buyer saved = buyerService.registerBuyer(buyer);
        String token = jwtUtil.generateToken(saved.getEmail(), "BUYER");
        return ResponseEntity.ok(new AuthResponse(saved.getId(), token, saved.getEmail(), "BUYER", saved.getName()));
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        log.info("POST /api/auth/login - email: {}", request.getEmail());

        return buyerService.getBuyerByEmail(request.getEmail())
                .filter(buyer -> passwordEncoder.matches(request.getPassword(), buyer.getPassword()))
                .map(buyer -> {
                    String token = jwtUtil.generateToken(buyer.getEmail(), "BUYER");
                    return ResponseEntity.ok(new AuthResponse(buyer.getId(), token, buyer.getEmail(), "BUYER", buyer.getName()));
                })
                .orElse(ResponseEntity.status(401).build());
    }
}