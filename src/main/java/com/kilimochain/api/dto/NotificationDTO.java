package com.kilimochain.api.dto;

import com.kilimochain.api.enums.NotificationType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDTO {
    private Long id;
    private String recipientPhone;
    private NotificationType type;
    private String message;
    private String relatedHarvestId;
    private String relatedBuyerRequestId;
    private String relatedTransactionId;
    private Boolean isRead;
    private String deliveryStatus;
    private String smsReference;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
    private LocalDateTime deliveredAt;
}
