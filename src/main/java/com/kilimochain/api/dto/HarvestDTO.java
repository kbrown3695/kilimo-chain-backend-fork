package com.kilimochain.api.dto;

import com.kilimochain.api.enums.HarvestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HarvestDTO {
    private Long id;
    private Long farmerId;
    private String farmerName;
    private String farmerPhone;
    private String cropName;
    private String category;
    private BigDecimal quantity;
    private String unit;
    private BigDecimal pricePerUnit;
    private BigDecimal pricePerKg;
    private BigDecimal quantityKg;
    private String county;
    private LocalDate harvestDate;
    private HarvestStatus status;
    private LocalDateTime listedAt;
}
