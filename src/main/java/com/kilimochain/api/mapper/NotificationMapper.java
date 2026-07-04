package com.kilimochain.api.mapper;

import com.kilimochain.api.dto.NotificationDTO;
import com.kilimochain.api.entity.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationMapper {

    public NotificationDTO toDTO(Notification notification) {
        if (notification == null) {
            return null;
        }

        return NotificationDTO.builder()
                .id(notification.getId())
                .recipientPhone(notification.getRecipientPhone())
                .type(notification.getType())
                .message(notification.getMessage())
                .relatedHarvestId(notification.getRelatedHarvestId())
                .relatedBuyerRequestId(notification.getRelatedBuyerRequestId())
                .relatedTransactionId(notification.getRelatedTransactionId())
                .isRead(notification.getIsRead())
                .deliveryStatus(notification.getDeliveryStatus())
                .smsReference(notification.getSmsReference())
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .deliveredAt(notification.getDeliveredAt())
                .build();
    }

    public Notification toEntity(NotificationDTO dto, Notification notification) {
        if (dto == null) {
            return null;
        }

        notification.setRecipientPhone(dto.getRecipientPhone());
        notification.setType(dto.getType());
        notification.setMessage(dto.getMessage());
        notification.setRelatedHarvestId(dto.getRelatedHarvestId());
        notification.setRelatedBuyerRequestId(dto.getRelatedBuyerRequestId());
        notification.setRelatedTransactionId(dto.getRelatedTransactionId());
        notification.setIsRead(dto.getIsRead());
        notification.setDeliveryStatus(dto.getDeliveryStatus());
        notification.setSmsReference(dto.getSmsReference());

        return notification;
    }
}
