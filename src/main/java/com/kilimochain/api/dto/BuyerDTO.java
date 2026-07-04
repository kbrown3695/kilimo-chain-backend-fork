package com.kilimochain.api.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BuyerDTO {
    private Long id;
    private String name;
    private String email;
    private String phone;
    private String companyName;
    private String location;
    private LocalDateTime registeredAt;
    private Boolean isActive;
}
