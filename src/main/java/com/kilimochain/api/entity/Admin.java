// ── Admin.java ────────────────────────────────────────────────────
package com.kilimochain.api.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "admins")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Admin {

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
    private String cooperativeName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AdminRole role = AdminRole.COOPERATIVE_MANAGER;

    @Column(updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public enum AdminRole {
        SUPER_ADMIN, COOPERATIVE_MANAGER
    }
}