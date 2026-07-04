package com.kilimochain.api.dto;

import com.kilimochain.api.enums.TransactionStatus;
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
public class TransactionDTO {
    private Long id;
    private Long buyerRequestId;
    private String mpesaReference;
    private BigDecimal amount;
    private TransactionStatus status;
    private LocalDateTime initiatedAt;
    private LocalDateTime completedAt;
}
