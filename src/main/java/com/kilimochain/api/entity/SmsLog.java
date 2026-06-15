package com.kilimochain.api.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "sms_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SmsLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String phoneNumber;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String messageContent;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SmsDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SmsStatus status = SmsStatus.SENT;

    private String deliveryStatus;

    @Column(updatable = false)
    private LocalDateTime sentAt = LocalDateTime.now();

    public enum SmsDirection {
        INBOUND, OUTBOUND
    }

    public enum SmsStatus {
        SENT, DELIVERED, FAILED
    }
}
