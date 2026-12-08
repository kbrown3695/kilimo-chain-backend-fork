package com.kilimochain.api.service;

import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.entity.AdminActivityLog;
import com.kilimochain.api.enums.AdminActivityType;
import com.kilimochain.api.repository.AdminActivityLogRepository;
import com.kilimochain.api.repository.AdminRepository;
import com.kilimochain.api.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminActivityLogService {

    private final AdminActivityLogRepository activityLogRepository;
    private final AdminRepository adminRepository;

    // ── Existing admin logging (unchanged) ─────────────────────────
    @Transactional
    public AdminActivityLog logActivity(String adminEmail, AdminActivityType activityType, String description) {
        return logActivity(adminEmail, activityType, description, null, null, null);
    }

    @Transactional
    public AdminActivityLog logActivity(String adminEmail, AdminActivityType activityType, String description,
            String targetEntityType, Long targetEntityId, String metadata) {
        try {
            Admin admin = adminRepository.findByEmail(adminEmail)
                    .orElseThrow(() -> new ResourceNotFoundException("Admin not found: " + adminEmail));

            AdminActivityLog activityLog = AdminActivityLog.builder()
                    .admin(admin)
                    .activityType(activityType)
                    .description(description)
                    .targetEntityType(targetEntityType)
                    .targetEntityId(targetEntityId)
                    .metadata(metadata)
                    .build();

            AdminActivityLog saved = activityLogRepository.save(activityLog);
            log.info("Activity logged - Admin: {}, Type: {}, Description: {}", adminEmail, activityType, description);
            return saved;
        } catch (ResourceNotFoundException e) {
            log.warn("Could not log activity - admin not found: {}. Activity: {} - Description: {}", adminEmail,
                    activityType, description);
            return null;
        } catch (Exception e) {
            log.error("Failed to log activity: {}", e.getMessage());
            return null;
        }
    }

    // ── NEW: buyer-side audit logging ──────────────────────────────
    /**
     * Log an activity attributed to a BUYER. Uses the same
     * admin_activity_logs table with admin_id = NULL and metadata
     * capturing the actor. This way failed buyer 2FA attempts,
     * buyer 2FA enable/disable, etc. are actually persisted instead
     * of being dropped with a WARN.
     *
     * Note: requires admin_id to be nullable. See the schema note below.
     */
    @Transactional
    public AdminActivityLog logBuyerActivity(String buyerEmail, AdminActivityType activityType,
            String description, Long buyerId) {
        try {
            String metadata = "{\"actor\":\"" + escapeJson(buyerEmail)
                    + "\",\"actorType\":\"BUYER\"}";

            AdminActivityLog activityLog = AdminActivityLog.builder()
                    .admin(null) // no admin actor
                    .activityType(activityType)
                    .description(description)
                    .targetEntityType("Buyer")
                    .targetEntityId(buyerId)
                    .metadata(metadata)
                    .build();

            AdminActivityLog saved = activityLogRepository.save(activityLog);
            log.info("Buyer activity logged - Buyer: {}, Type: {}, Description: {}",
                    buyerEmail, activityType, description);
            return saved;
        } catch (Exception e) {
            log.error("Failed to log buyer activity for {}: {}", buyerEmail, e.getMessage());
            return null;
        }
    }

    // ── Unchanged read methods ─────────────────────────────────────
    public List<AdminActivityLog> getActivityLogsByAdmin(Long adminId) {
        return activityLogRepository.findByAdminIdOrderByCreatedAtDesc(adminId);
    }

    public List<AdminActivityLog> getActivityLogsByActivityType(AdminActivityType activityType) {
        return activityLogRepository.findByActivityTypeOrderByCreatedAtDesc(activityType);
    }

    public List<AdminActivityLog> getActivityLogsByDateRange(LocalDateTime start, LocalDateTime end) {
        return activityLogRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
    }

    public List<AdminActivityLog> getActivityLogsByAdminAndDateRange(Long adminId, LocalDateTime start,
            LocalDateTime end) {
        return activityLogRepository.findByAdminIdAndCreatedAtBetweenOrderByCreatedAtDesc(adminId, start, end);
    }

    public List<AdminActivityLog> getActivityLogsForEntity(String entityType, Long entityId) {
        return activityLogRepository.findByTargetEntityTypeAndTargetEntityIdOrderByCreatedAtDesc(entityType, entityId);
    }

    public List<AdminActivityLog> getAllActivityLogs() {
        return activityLogRepository.findAllByOrderByCreatedAtDesc();
    }

    public AdminActivityLog getActivityLogById(Long id) {
        return activityLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Activity log not found: " + id));
    }

    // ── Helper ─────────────────────────────────────────────────────
    private static String escapeJson(String s) {
        if (s == null)
            return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}