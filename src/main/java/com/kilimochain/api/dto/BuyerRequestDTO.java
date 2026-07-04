package com.kilimochain.api.dto;

import com.kilimochain.api.enums.BuyerRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BuyerRequestDTO {
    private Long id;
    private Long buyerId;
    private String buyerName;
    private String buyerEmail;
    private Long harvestId;
    private String cropName;
    private String farmerPhone;
    private BigDecimal quantityRequested;
    private String unit;
    private BigDecimal totalAmount;
    private BuyerRequestStatus status;
    private LocalDateTime requestedAt;
    private LocalDateTime updatedAt;
}
