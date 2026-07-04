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
public class FarmerDTO {
    private Long id;
    private String name;
    private String phone;
    private String mainCrop;
    private String location;
    private String county;
    private LocalDateTime registeredAt;
    private Boolean isVerified;
    private Boolean isActive;
}
