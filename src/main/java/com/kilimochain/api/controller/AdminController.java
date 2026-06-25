package com.kilimochain.api.controller;

import com.kilimochain.api.dto.AuthRequest;
import com.kilimochain.api.dto.AuthResponse;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.entity.Buyer.BuyerStatus;
import com.kilimochain.api.entity.Farmer.FarmerStatus;
import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.entity.SmsLog.SmsDirection;
import com.kilimochain.api.repository.SmsLogRepository;
import com.kilimochain.api.security.JwtUtil;
import com.kilimochain.api.service.AdminService;
import com.kilimochain.api.service.BuyerService;
import com.kilimochain.api.service.FarmerService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final AdminService adminService;
    private final FarmerService farmerService;
    private final BuyerService buyerService;
    private final SmsLogRepository smsLogRepository;
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    // ── Auth (public) ─────────────────────────────────────────────

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody AuthRequest request) {
        log.info("POST /api/admin/login - email: {}", request.getEmail());
        return adminService.getByEmail(request.getEmail())
                .filter(admin -> passwordEncoder.matches(request.getPassword(), admin.getPassword()))
                .map(admin -> {
                    String token = jwtUtil.generateToken(admin.getEmail(), admin.getRole().name());
                    return ResponseEntity.ok(new AuthResponse(
                            token, admin.getEmail(), admin.getRole().name(), admin.getName()));
                })
                .orElse(ResponseEntity.status(401).build());
    }

    @PostMapping("/register")
    public ResponseEntity<Admin> register(@RequestBody Admin admin) {
        log.info("POST /api/admin/register - email: {}", admin.getEmail());
        return ResponseEntity.ok(adminService.createAdmin(admin));
    }

    // ── Admin management ──────────────────────────────────────────

    @GetMapping
    public ResponseEntity<List<Admin>> getAll() {
        return ResponseEntity.ok(adminService.getAllAdmins());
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
        return ResponseEntity.ok(farmerService.updateStatus(id, status));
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
        return ResponseEntity.ok(buyerService.updateStatus(id, status));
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
}
