// ── service/AdminService.java ─────────────────────────────────────
package com.kilimochain.api.service;

import com.kilimochain.api.dto.PaginatedResponse;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.repository.AdminRepository;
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
public class AdminService {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;

    @CacheEvict(value = "admins", allEntries = true)
    public Admin createAdmin(Admin admin) {
        if (adminRepository.existsByEmail(admin.getEmail())) {
            throw new RuntimeException("Admin email already exists: " + admin.getEmail());
        }
        admin.setPassword(passwordEncoder.encode(admin.getPassword()));
        log.info("Creating admin: {}", admin.getEmail());
        return adminRepository.save(admin);
    }

    public Optional<Admin> getByEmail(String email) {
        return adminRepository.findByEmail(email);
    }

    public Optional<Admin> getById(Long id) {
        return adminRepository.findById(id);
    }

    public List<Admin> getAllAdmins() {
        return adminRepository.findAll();
    }

    @Cacheable(value = "admins", key = "'all:' + #pageable.pageNumber + ':' + #pageable.pageSize")
    public PaginatedResponse<Admin> getAllAdminsPaginated(Pageable pageable) {
        log.info("Fetching all admins - page: {}, size: {}", pageable.getPageNumber(), pageable.getPageSize());
        Page<Admin> page = adminRepository.findAll(pageable);
        return mapPageToPaginatedResponse(page);
    }

    private PaginatedResponse<Admin> mapPageToPaginatedResponse(Page<Admin> page) {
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