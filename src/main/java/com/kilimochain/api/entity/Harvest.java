package com.kilimochain.api.entity;

import com.kilimochain.api.enums.HarvestStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "harvests")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Harvest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "farmer_id", nullable = false)
    private Farmer farmer;

    @Column(nullable = false)
    private String cropName;

    @Column(nullable = false)
    private String category;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(nullable = false)
    private BigDecimal availableQuantity;

    @Column(nullable = false)
    private String unit;

    @Column(nullable = false)
    private BigDecimal pricePerUnit;

    @Column(nullable = false)
    private BigDecimal pricePerKg;

    @Column(nullable = false)
    private BigDecimal quantityKg;

    @Column(nullable = false)
    private String county;

    private LocalDate harvestDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private HarvestStatus status = HarvestStatus.AVAILABLE;

    @Column(updatable = false)
    private LocalDateTime listedAt = LocalDateTime.now();
}
