package com.kilimochain.api.controller;

import com.kilimochain.api.dto.*;
import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.enums.AdminActivityType;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.security.JwtUtil;
import com.kilimochain.api.service.AdminActivityLogService;
import com.kilimochain.api.service.BuyerService;
import com.kilimochain.api.service.RefreshTokenService;
import com.kilimochain.api.service.TwoFactorService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final BuyerService buyerService;
    private final TwoFactorService twoFactorService;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final AdminActivityLogService adminActivityLogService;
    private final RefreshTokenService refreshTokenService;

    @Value("${jwt.expiry-ms}")
    private long accessExpiryMs;

    private long expiresInSeconds() {
        return accessExpiryMs / 1000L;
    }

    // ── Register ──────────────────────────────────────────────────
    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody Buyer buyer) {
        log.info("POST /api/auth/register - email: {}", buyer.getEmail());
        Buyer saved = buyerService.registerBuyer(buyer);
        adminActivityLogService.logActivity("system", AdminActivityType.BUYER_REGISTERED,
                "Buyer registered: " + buyer.getEmail(),
                "Buyer", saved.getId(), null);

        String access = jwtUtil.generateToken(saved.getEmail(), "BUYER");
        String refresh = refreshTokenService.issue(saved.getEmail(), "BUYER");
        return ResponseEntity.ok(AuthResponse.of(saved.getId(), access, refresh, expiresInSeconds(),
                saved.getEmail(), "BUYER", saved.getName(), false, saved.isTwoFactorEnabled()));
    }

    // ── Login (step 1: password) ─────────────────────────────────
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        log.info("POST /api/auth/login - email: {}", request.getEmail());

        return buyerService.getBuyerByEmail(request.getEmail())
                .filter(b -> passwordEncoder.matches(request.getPassword(), b.getPassword()))
                .map(buyer -> {
                    if (buyer.isTwoFactorEnabled()) {
                        String temp = jwtUtil.generateTempToken(buyer.getEmail(), "BUYER");
                        log.info("Login step 1 OK for {} — awaiting 2FA code", buyer.getEmail());
                        return ResponseEntity.ok(AuthResponse.pending2fa(
                                buyer.getId(), temp, buyer.getEmail(), "BUYER", buyer.getName()));
                    }
                    String access = jwtUtil.generateToken(buyer.getEmail(), "BUYER");
                    String refresh = refreshTokenService.issue(buyer.getEmail(), "BUYER");
                    return ResponseEntity.ok(AuthResponse.of(buyer.getId(), access, refresh, expiresInSeconds(),
                            buyer.getEmail(), "BUYER", buyer.getName(), false, false));
                })
                .orElse(ResponseEntity.status(401).build());
    }

    // ── Login (step 2: 2FA code) ─────────────────────────────────
    @PostMapping("/2fa/validate")
    public ResponseEntity<?> validateTwoFactor(@RequestBody TwoFactorValidateRequest req) {
        log.info("POST /api/auth/2fa/validate");

        Claims claims;
        try {
            claims = jwtUtil.parseClaims(req.getTempToken());
        } catch (ExpiredJwtException e) {
            return ResponseEntity.status(401).body("{\"error\":\"temp_token_expired\"}");
        } catch (JwtException | IllegalArgumentException e) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid_temp_token\"}");
        }
        if (!Boolean.TRUE.equals(claims.get("pending2fa"))
                || !"temp2fa".equals(claims.get("type"))) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid_temp_token\"}");
        }

        String email = claims.getSubject();
        Buyer buyer = buyerService.getBuyerByEmail(email).orElse(null);
        if (buyer == null) {
            return ResponseEntity.status(401).build();
        }

        boolean ok = twoFactorService.validateBuyerCode(buyer, req.getCode());
        if (!ok) {
            adminActivityLogService.logBuyerActivity(email, AdminActivityType.TWO_FA_FAILED,
                    "Failed 2FA attempt during login", buyer.getId());
            return ResponseEntity.status(401).body("{\"error\":\"invalid_2fa_code\"}");
        }

        String access = jwtUtil.generateToken(buyer.getEmail(), "BUYER");
        String refresh = refreshTokenService.issue(buyer.getEmail(), "BUYER");
        return ResponseEntity.ok(AuthResponse.of(buyer.getId(), access, refresh, expiresInSeconds(),
                buyer.getEmail(), "BUYER", buyer.getName(), false, true));
    }

    // ── Refresh access token ─────────────────────────────────────
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody RefreshTokenRequest req) {
        if (req.getRefreshToken() == null || req.getRefreshToken().isBlank()) {
            return ResponseEntity.status(401).body("{\"error\":\"missing_refresh_token\"}");
        }

        RefreshTokenService.RotationResult rotation;
        try {
            rotation = refreshTokenService.rotate(req.getRefreshToken());
        } catch (InvalidRequestException e) {
            log.warn("Refresh rejected: {}", e.getMessage());
            return ResponseEntity.status(401).body("{\"error\":\"invalid_refresh_token\"}");
        }

        Buyer buyer = buyerService.getBuyerByEmail(rotation.getEmail()).orElse(null);
        if (buyer == null) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid_refresh_token\"}");
        }

        String access = jwtUtil.generateToken(buyer.getEmail(), "BUYER");
        return ResponseEntity.ok(AuthResponse.of(buyer.getId(), access, rotation.getNewRefreshToken(),
                expiresInSeconds(),
                buyer.getEmail(), "BUYER", buyer.getName(), false, buyer.isTwoFactorEnabled()));
    }

    // ── Logout ───────────────────────────────────────────────────
    @PostMapping("/logout")
    public ResponseEntity<?> logout(@RequestBody(required = false) LogoutRequest req) {
        if (req != null && req.getRefreshToken() != null && !req.getRefreshToken().isBlank()) {
            try {
                refreshTokenService.revoke(req.getRefreshToken());
            } catch (Exception e) {
                log.debug("Logout: could not revoke presented refresh token: {}", e.getMessage());
            }
        }
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getName() != null
                && !"anonymousUser".equals(auth.getName())) {
            refreshTokenService.revokeAllForUser(auth.getName());
        }
        return ResponseEntity.ok("{\"message\":\"logged out\"}");
    }

    // ── 2FA: status ──────────────────────────────────────────────
    @GetMapping("/2fa/status")
    public ResponseEntity<?> status() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return buyerService.getBuyerByEmail(email)
                .map(b -> ResponseEntity.ok(java.util.Map.of(
                        "twoFactorEnabled", b.isTwoFactorEnabled(),
                        "confirmedAt", b.getTwoFactorConfirmedAt() != null
                                ? b.getTwoFactorConfirmedAt().toString()
                                : "")))
                .orElse(ResponseEntity.status(401).build());
    }

    // ── 2FA: setup ───────────────────────────────────────────────
    @PostMapping("/2fa/setup")
    public ResponseEntity<TwoFactorSetupResponse> setup() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Buyer buyer = buyerService.getBuyerByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("Buyer not found"));
        return ResponseEntity.ok(twoFactorService.startSetupForBuyer(buyer.getId()));
    }

    // ── 2FA: verify first code + enable ──────────────────────────
    @PostMapping("/2fa/verify")
    public ResponseEntity<?> verify(@RequestBody TwoFactorVerifyRequest req) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Buyer buyer = buyerService.getBuyerByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("Buyer not found"));

        List<String> backupCodes = twoFactorService.verifyAndEnableForBuyer(buyer.getId(), req.getCode());
        adminActivityLogService.logBuyerActivity(email, AdminActivityType.TWO_FA_ENABLED,
                "2FA enabled", buyer.getId());

        return ResponseEntity.ok(java.util.Map.of(
                "message", "2FA enabled",
                "backupCodes", backupCodes));
    }

    // ── 2FA: disable ─────────────────────────────────────────────
    @PostMapping("/2fa/disable")
    public ResponseEntity<?> disable(@RequestBody TwoFactorDisableRequest req) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Buyer buyer = buyerService.getBuyerByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("Buyer not found"));

        if (!passwordEncoder.matches(req.getPassword(), buyer.getPassword())) {
            return ResponseEntity.status(401).body("Password incorrect");
        }
        boolean ok = twoFactorService.validateBuyerCode(buyer, req.getCode());
        if (!ok) {
            return ResponseEntity.status(401).body("Invalid 2FA code");
        }

        twoFactorService.disableForBuyer(buyer.getId());
        adminActivityLogService.logBuyerActivity(email, AdminActivityType.TWO_FA_DISABLED,
                "2FA disabled", buyer.getId());
        return ResponseEntity.ok("2FA disabled");
    }

    // ── Change password ──────────────────────────────────────────
    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestBody ChangePasswordRequest request) {
        log.info("POST /api/auth/change-password");

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            return ResponseEntity.badRequest().body("Passwords do not match");
        }

        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return buyerService.getBuyerByEmail(email)
                .map(buyer -> {
                    buyerService.changePassword(buyer.getId(),
                            request.getCurrentPassword(), request.getNewPassword());
                    refreshTokenService.revokeAllForUser(email);
                    log.info("Buyer {} changed password; all refresh tokens revoked", email);
                    return ResponseEntity.ok("Password changed successfully");
                })
                .orElse(ResponseEntity.status(401).build());
    }
}