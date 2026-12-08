package com.kilimochain.api.repository;

import com.kilimochain.api.entity.AdminActivityLog;
import com.kilimochain.api.enums.AdminActivityType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AdminActivityLogRepository extends JpaRepository<AdminActivityLog, Long> {
    List<AdminActivityLog> findByAdminIdOrderByCreatedAtDesc(Long adminId);

    List<AdminActivityLog> findByActivityTypeOrderByCreatedAtDesc(AdminActivityType activityType);

    List<AdminActivityLog> findByCreatedAtBetweenOrderByCreatedAtDesc(LocalDateTime start, LocalDateTime end);

    List<AdminActivityLog> findByAdminIdAndCreatedAtBetweenOrderByCreatedAtDesc(Long adminId, LocalDateTime start, LocalDateTime end);

    List<AdminActivityLog> findByTargetEntityTypeAndTargetEntityIdOrderByCreatedAtDesc(String targetEntityType, Long targetEntityId);

    List<AdminActivityLog> findAllByOrderByCreatedAtDesc();
}
