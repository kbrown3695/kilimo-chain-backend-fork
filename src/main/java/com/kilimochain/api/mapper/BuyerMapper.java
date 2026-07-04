package com.kilimochain.api.mapper;

import com.kilimochain.api.dto.BuyerDTO;
import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.enums.BuyerStatus;
import org.springframework.stereotype.Component;

@Component
public class BuyerMapper {

    public BuyerDTO toDTO(Buyer buyer) {
        if (buyer == null) {
            return null;
        }

        return BuyerDTO.builder()
                .id(buyer.getId())
                .name(buyer.getName())
                .email(buyer.getEmail())
                .phone(buyer.getPhoneNumber())
                .companyName(buyer.getCompanyName())
                .location(buyer.getCounty())
                .registeredAt(buyer.getRegisteredAt())
                .isActive(buyer.getStatus() == BuyerStatus.ACTIVE)
                .build();
    }

    public Buyer toEntity(BuyerDTO dto, Buyer buyer) {
        if (dto == null) {
            return null;
        }

        buyer.setName(dto.getName());
        buyer.setEmail(dto.getEmail());
        buyer.setPhoneNumber(dto.getPhone());
        buyer.setCompanyName(dto.getCompanyName());
        buyer.setCounty(dto.getLocation());
        buyer.setStatus(Boolean.TRUE.equals(dto.getIsActive()) ? BuyerStatus.ACTIVE : BuyerStatus.INACTIVE);

        return buyer;
    }
}
