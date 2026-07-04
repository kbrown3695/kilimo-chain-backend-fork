package com.kilimochain.api.repository;

import com.kilimochain.api.entity.SmsLog;
import com.kilimochain.api.enums.SmsDirection;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SmsLogRepository extends JpaRepository<SmsLog, Long> {
    List<SmsLog> findByPhoneNumber(String phoneNumber);

    List<SmsLog> findByDirection(SmsDirection direction);

    List<SmsLog> findByPhoneNumberAndDirection(String phoneNumber, SmsDirection direction);

    long countByDirection(SmsDirection direction);
}
