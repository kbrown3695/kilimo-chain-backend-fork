// ── controller/AdminController.java ──────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.dto.AuthRequest;
import com.kilimochain.api.dto.AuthResponse;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.security.JwtUtil;
import com.kilimochain.api.service.AdminService;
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
    private final JwtUtil jwtUtil;
    private final PasswordEncoder passwordEncoder;

    // Public: Admin login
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

    // Public: seed first admin (remove in production)
    @PostMapping("/register")
    public ResponseEntity<Admin> register(@RequestBody Admin admin) {
        log.info("POST /api/admin/register - email: {}", admin.getEmail());
        return ResponseEntity.ok(adminService.createAdmin(admin));
    }

    // Protected: list all admins
    @GetMapping
    public ResponseEntity<List<Admin>> getAll() {
        log.info("GET /api/admin");
        return ResponseEntity.ok(adminService.getAllAdmins());
    }

    // Protected: get admin by id
    @GetMapping("/{id}")
    public ResponseEntity<Admin> getById(@PathVariable Long id) {
        log.info("GET /api/admin/{}", id);
        return adminService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
