package com.kilimochain.api.controller;

import com.kilimochain.api.dto.AuthRequest;
import com.kilimochain.api.dto.AuthResponse;
import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.dto.RefreshTokenRequest;
import com.kilimochain.api.dto.LogoutRequest;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.enums.SmsDirection;
import com.kilimochain.api.enums.BuyerStatus;
import com.kilimochain.api.enums.FarmerStatus;
import com.kilimochain.api.enums.AdminActivityType;
import com.kilimochain.api.repository.SmsLogRepository;
import com.kilimochain.api.security.JwtUtil;
import com.kilimochain.api.service.AdminService;
import com.kilimochain.api.service.AdminActivityLogService;
import com.kilimochain.api.service.BuyerService;
import com.kilimochain.api.service.FarmerService;
import com.kilimochain.api.service.RefreshTokenService;
import com.kilimochain.api.dto.TwoFactorSetupResponse;
import com.kilimochain.api.dto.TwoFactorValidateRequest;
import com.kilimochain.api.dto.TwoFactorVerifyRequest;
import com.kilimochain.api.dto.TwoFactorDisableRequest;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.service.TwoFactorService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final AdminService adminService;
    private final FarmerService farmerService;
    private final BuyerService buyerService;
    private final TwoFactorService twoFactorService;
    private final SmsLogRepository smsLogRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;
    private final AdminActivityLogService adminActivityLogService;
    private final RefreshTokenService refreshTokenService; 

    @Value("${jwt.expiry-ms}")
    private long accessExpiryMs;

    private long expiresInSeconds() {
        return accessExpiryMs / 1000L;
    }

    // ── Auth (public) ─────────────────────────────────────────────

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        log.info("POST /api/admin/login - email: {}", request.getEmail());
        return adminService.getByEmail(request.getEmail())
                .filter(admin -> passwordEncoder.matches(request.getPassword(), admin.getPassword()))
                .map(admin -> {
                    if (admin.isTwoFactorEnabled()) {
                        String temp = jwtUtil.generateTempToken(admin.getEmail(), admin.getRole().name());
                        return ResponseEntity.ok(AuthResponse.pending2fa(
                                admin.getId(), temp, admin.getEmail(),
                                admin.getRole().name(), admin.getName()));
                    }
                    String access = jwtUtil.generateToken(admin.getEmail(), admin.getRole().name());
                    String refresh = refreshTokenService.issue(admin.getEmail(), "ADMIN");
                    return ResponseEntity.ok(AuthResponse.of(
                            admin.getId(), access, refresh, expiresInSeconds(),
                            admin.getEmail(), admin.getRole().name(), admin.getName(),
                            false, admin.isTwoFactorEnabled()));
                })
                .orElse(ResponseEntity.status(401).build());
    }

    @PostMapping("/register")
    public ResponseEntity<Admin> register(@RequestBody Admin admin) {
        log.info("POST /api/admin/register - email: {}", admin.getEmail());
        Admin created = adminService.createAdmin(admin);
        adminActivityLogService.logActivity("system", AdminActivityType.ADMIN_REGISTERED,
                "New admin registered: " + admin.getEmail(),
                "Admin", created.getId(), null);
        return ResponseEntity.ok(created);
    }

    // ── 2FA (admin) ──────────────────────────────────────────────
    @PostMapping("/2fa/validate")
    public ResponseEntity<?> validateTwoFactor(@RequestBody TwoFactorValidateRequest req) {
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
        Admin admin = adminService.getByEmail(email).orElse(null);
        if (admin == null)
            return ResponseEntity.status(401).build();

        if (!twoFactorService.validateAdminCode(admin, req.getCode())) {
            adminActivityLogService.logActivity(email, AdminActivityType.TWO_FA_FAILED,
                    "Failed 2FA attempt during login", "Admin", admin.getId(), null);
            return ResponseEntity.status(401).body("Invalid 2FA code");
        }
        String access = jwtUtil.generateToken(admin.getEmail(), admin.getRole().name());
        String refresh = refreshTokenService.issue(admin.getEmail(), "ADMIN");
        return ResponseEntity.ok(AuthResponse.of(
                admin.getId(), access, refresh, expiresInSeconds(),
                admin.getEmail(), admin.getRole().name(), admin.getName(),
                false, true));
    }

    @GetMapping("/2fa/status")
    public ResponseEntity<?> twoFactorStatus() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        return adminService.getByEmail(email)
                .map(a -> ResponseEntity.ok(Map.of(
                        "twoFactorEnabled", a.isTwoFactorEnabled(),
                        "confirmedAt", a.getTwoFactorConfirmedAt() != null
                                ? a.getTwoFactorConfirmedAt().toString()
                                : "")))
                .orElse(ResponseEntity.status(401).build());
    }

    @PostMapping("/2fa/setup")
    public ResponseEntity<TwoFactorSetupResponse> setupTwoFactor() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin admin = adminService.getByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("Admin not found"));
        return ResponseEntity.ok(twoFactorService.startSetupForAdmin(admin.getId()));
    }

    @PostMapping("/2fa/verify")
    public ResponseEntity<?> verifyTwoFactor(@RequestBody TwoFactorVerifyRequest req) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin admin = adminService.getByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("Admin not found"));

        List<String> backupCodes;
        try {
            backupCodes = twoFactorService.verifyAndEnableForAdmin(admin.getId(), req.getCode());
        } catch (InvalidRequestException e) {
            // Diagnostic before the exception bubbles up to GlobalExceptionHandler
            log.warn(
                    "2FA verify failed for admin {}: code length={}, secretPresent={}, enabled={}, confirmedAt={}, reason={}",
                    admin.getEmail(),
                    req.getCode() == null ? 0 : req.getCode().length(),
                    admin.getTwoFactorSecret() != null,
                    admin.isTwoFactorEnabled(),
                    admin.getTwoFactorConfirmedAt(),
                    e.getMessage());
            throw e;
        }

        adminActivityLogService.logActivity(email, AdminActivityType.TWO_FA_ENABLED,
                "2FA enabled", "Admin", admin.getId(), null);
        return ResponseEntity.ok(Map.of("message", "2FA enabled", "backupCodes", backupCodes));
    }

    @PostMapping("/2fa/disable")
    public ResponseEntity<?> disableTwoFactor(@RequestBody TwoFactorDisableRequest req) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Admin admin = adminService.getByEmail(email)
                .orElseThrow(() -> new InvalidRequestException("Admin not found"));

        if (!passwordEncoder.matches(req.getPassword(), admin.getPassword())) {
            return ResponseEntity.status(401).body("Password incorrect");
        }
        if (!twoFactorService.validateAdminCode(admin, req.getCode())) {
            return ResponseEntity.status(401).body("Invalid 2FA code");
        }
        twoFactorService.disableForAdmin(admin.getId());
        adminActivityLogService.logActivity(email, AdminActivityType.TWO_FA_DISABLED,
                "2FA disabled", "Admin", admin.getId(), null);
        return ResponseEntity.ok("2FA disabled");
    }

    // ── Admin refresh / logout ──────────────────────────────────
    @PostMapping("/refresh")
    public ResponseEntity<?> refresh(@RequestBody RefreshTokenRequest req) {
        if (req.getRefreshToken() == null || req.getRefreshToken().isBlank()) {
            return ResponseEntity.status(401).body("{\"error\":\"missing_refresh_token\"}");
        }
        RefreshTokenService.RotationResult rotation;
        try {
            rotation = refreshTokenService.rotate(req.getRefreshToken());
        } catch (InvalidRequestException e) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid_refresh_token\"}");
        }
        if (!"ADMIN".equals(rotation.getUserType())) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid_refresh_token\"}");
        }
        Admin admin = adminService.getByEmail(rotation.getEmail()).orElse(null);
        if (admin == null) {
            return ResponseEntity.status(401).body("{\"error\":\"invalid_refresh_token\"}");
        }
        String access = jwtUtil.generateToken(admin.getEmail(), admin.getRole().name());
        return ResponseEntity.ok(AuthResponse.of(
                admin.getId(), access, rotation.getNewRefreshToken(), expiresInSeconds(),
                admin.getEmail(), admin.getRole().name(), admin.getName(),
                false, admin.isTwoFactorEnabled()));
    }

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

    // ── Admin management ──────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<Admin>> getAll() {
        return ResponseEntity.ok(adminService.getAllAdmins());
    }

    @GetMapping("/paginated")
    public ResponseEntity<PaginatedResponse<Admin>> getAllPaginated(
            @PageableDefault(size = 10, page = 0, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        log.info("GET /api/admin/paginated - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        return ResponseEntity.ok(adminService.getAllAdminsPaginated(pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Admin> getById(@PathVariable Long id) {
        return adminService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ── Farmer status management ──────────────────────────────────

    @PutMapping("/farmers/{id}/status")
    public ResponseEntity<?> updateFarmerStatus(
            @PathVariable Long id,
            @RequestParam FarmerStatus status) {
        log.info("PUT /api/admin/farmers/{}/status -> {}", id, status);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Object updated = farmerService.updateStatus(id, status);
        adminActivityLogService.logActivity(email, AdminActivityType.FARMER_STATUS_CHANGED,
                "Farmer status changed to: " + status.name(),
                "Farmer", id, null);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/farmers/{id}/verify")
    public ResponseEntity<?> verifyFarmer(@PathVariable Long id) {
        log.info("POST /api/admin/farmers/{}/verify", id);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Object updated = farmerService.verifyFarmer(id);
        adminActivityLogService.logActivity(email, AdminActivityType.FARMER_VERIFIED,
                "Farmer verified and approved",
                "Farmer", id, null);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/farmers/{id}/reject")
    public ResponseEntity<?> rejectFarmer(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {
        log.info("POST /api/admin/farmers/{}/reject - reason: {}", id, reason);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        farmerService.updateStatus(id, FarmerStatus.REJECTED);
        adminActivityLogService.logActivity(email, AdminActivityType.FARMER_STATUS_CHANGED,
                "Farmer rejected. Reason: " + (reason != null ? reason : "No reason provided"),
                "Farmer", id, null);
        return ResponseEntity.ok("Farmer rejected successfully");
    }

    // ── Buyer management ─────────────────────────────────────────

    @GetMapping("/buyers")
    public ResponseEntity<List<?>> getAllBuyers() {
        log.info("GET /api/admin/buyers");
        return ResponseEntity.ok(buyerService.getAllBuyers());
    }

    // ── Buyer status management ───────────────────────────────────

    @PutMapping("/buyers/{id}/status")
    public ResponseEntity<?> updateBuyerStatus(
            @PathVariable Long id,
            @RequestParam BuyerStatus status) {
        log.info("PUT /api/admin/buyers/{}/status -> {}", id, status);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Object updated = buyerService.updateStatus(id, status);
        adminActivityLogService.logActivity(email, AdminActivityType.BUYER_STATUS_CHANGED,
                "Buyer status changed to: " + status.name(),
                "Buyer", id, null);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/buyers/{id}/verify")
    public ResponseEntity<?> verifyBuyer(@PathVariable Long id) {
        log.info("POST /api/admin/buyers/{}/verify", id);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        Object updated = buyerService.updateStatus(id, BuyerStatus.ACTIVE);
        adminActivityLogService.logActivity(email, AdminActivityType.BUYER_VERIFIED,
                "Buyer verified and approved",
                "Buyer", id, null);
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/buyers/{id}/reject")
    public ResponseEntity<?> rejectBuyer(
            @PathVariable Long id,
            @RequestParam(required = false) String reason) {
        log.info("POST /api/admin/buyers/{}/reject - reason: {}", id, reason);
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        buyerService.updateStatus(id, BuyerStatus.REJECTED);
        adminActivityLogService.logActivity(email, AdminActivityType.BUYER_STATUS_CHANGED,
                "Buyer rejected. Reason: " + (reason != null ? reason : "No reason provided"),
                "Buyer", id, null);
        return ResponseEntity.ok("Buyer rejected successfully");
    }

    // ── SMS log viewer ────────────────────────────────────────────

    @GetMapping("/sms-logs")
    public ResponseEntity<List<SmsLog>> getSmsLogs(
            @RequestParam(required = false) String phone,
            @RequestParam(required = false) SmsDirection direction) {
        log.info("GET /api/admin/sms-logs phone={} direction={}", phone, direction);

        if (phone != null && direction != null) {
            return ResponseEntity.ok(smsLogRepository.findByPhoneNumberAndDirection(phone, direction));
        }
        if (phone != null) {
            return ResponseEntity.ok(smsLogRepository.findByPhoneNumber(phone));
        }
        if (direction != null) {
            return ResponseEntity.ok(smsLogRepository.findByDirection(direction));
        }
        return ResponseEntity.ok(smsLogRepository.findAll());
    }

    // ── Activity Logs ────────────────────────────────────────────

    @GetMapping("/activity-logs")
    public ResponseEntity<?> getAllActivityLogs() {
        log.info("GET /api/admin/activity-logs");
        return ResponseEntity.ok(adminActivityLogService.getAllActivityLogs());
    }

    @GetMapping("/activity-logs/admin/{adminId}")
    public ResponseEntity<?> getActivityLogsByAdmin(@PathVariable Long adminId) {
        log.info("GET /api/admin/activity-logs/admin/{}", adminId);
        return ResponseEntity.ok(adminActivityLogService.getActivityLogsByAdmin(adminId));
    }

    @GetMapping("/activity-logs/type/{activityType}")
    public ResponseEntity<?> getActivityLogsByType(@PathVariable AdminActivityType activityType) {
        log.info("GET /api/admin/activity-logs/type/{}", activityType);
        return ResponseEntity.ok(adminActivityLogService.getActivityLogsByActivityType(activityType));
    }

    @GetMapping("/activity-logs/entity/{entityType}/{entityId}")
    public ResponseEntity<?> getActivityLogsForEntity(
            @PathVariable String entityType,
            @PathVariable Long entityId) {
        log.info("GET /api/admin/activity-logs/entity/{}/{}", entityType, entityId);
        return ResponseEntity.ok(adminActivityLogService.getActivityLogsForEntity(entityType, entityId));
    }
}