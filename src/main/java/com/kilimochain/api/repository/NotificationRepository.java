package com.kilimochain.api.repository;

import com.kilimochain.api.entity.Notification;
import com.kilimochain.api.enums.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Long> {
  List<Notification> findByRecipientPhone(String recipientPhone);
  List<Notification> findByType(NotificationType type);
  List<Notification> findByIsReadFalse();
}
