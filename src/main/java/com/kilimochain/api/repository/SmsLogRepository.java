// ── SmsLogRepository.java ─────────────────────────────────────────
package com.kilimochain.api.repository;

import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.entity.SmsLog.SmsDirection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SmsLogRepository extends JpaRepository<SmsLog, Long> {
    List<SmsLog> findByPhoneNumber(String phoneNumber);

    List<SmsLog> findByDirection(SmsDirection direction);

    List<SmsLog> findByPhoneNumberAndDirection(String phoneNumber, SmsDirection direction);
}