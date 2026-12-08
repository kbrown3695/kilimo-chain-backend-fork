package com.kilimochain.api.entity;

import com.kilimochain.api.enums.FarmerStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.time.LocalDateTime;

@Entity
@Table(name = "farmers")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Farmer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String phoneNumber;

    @Column(nullable = false, unique = true)
    private String idNumber;

    @Column(nullable = false)
    private String county;

    @Column(nullable = false)
    private String location;

    @Column
    private String mainCrop;

    @Column(nullable = false)
    private Boolean isVerified = false;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private FarmerStatus status = FarmerStatus.ACTIVE;

    @Column(updatable = false)
    private LocalDateTime registeredAt = LocalDateTime.now();
}