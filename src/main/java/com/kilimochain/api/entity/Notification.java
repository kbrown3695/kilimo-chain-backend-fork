package com.kilimochain.api.entity;

import com.kilimochain.api.enums.NotificationType;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Builder.Default;
import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String recipientPhone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NotificationType type;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String message;

    private String relatedHarvestId;

    private String relatedBuyerRequestId;

    private String relatedTransactionId;

    @Column(nullable = false)
    @Default
    private Boolean isRead = false;

    @Column(nullable = false)
    @Default
    private String deliveryStatus = "PENDING";

    private String smsReference;

    @Column(updatable = false)
    @Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime readAt;

    private LocalDateTime deliveredAt;

    public void markAsRead() {
        this.isRead = true;
        this.readAt = LocalDateTime.now();
    }

    public void markAsDelivered(String smsRef) {
        this.deliveryStatus = "DELIVERED";
        this.smsReference = smsRef;
        this.deliveredAt = LocalDateTime.now();
    }

    public void markAsFailed() {
        this.deliveryStatus = "FAILED";
    }
}
