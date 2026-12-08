package com.kilimochain.api.entity;

import com.kilimochain.api.enums.BuyerStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "buyers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Buyer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false)
    private String companyName;

    @Column(nullable = false)
    private String phoneNumber;

    @Column(nullable = false)
    private String county;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BuyerStatus status = BuyerStatus.ACTIVE;

    @Column(updatable = false)
    private LocalDateTime registeredAt = LocalDateTime.now();

    @Column(name = "two_factor_enabled", nullable = false, columnDefinition = "boolean default false")
    private boolean twoFactorEnabled = false;

    @Column(name = "two_factor_secret", length = 512)
    private String twoFactorSecret;

    @Column(name = "two_factor_backup_codes", length = 4096)
    private String twoFactorBackupCodes;

    @Column(name = "two_factor_confirmed_at")
    private LocalDateTime twoFactorConfirmedAt;

}