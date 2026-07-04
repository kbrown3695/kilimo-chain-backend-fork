package com.kilimochain.api.mapper;

import com.kilimochain.api.dto.FarmerDTO;
import com.kilimochain.api.entity.Farmer;
import com.kilimochain.api.enums.FarmerStatus;
import org.springframework.stereotype.Component;

@Component
public class FarmerMapper {

    public FarmerDTO toDTO(Farmer farmer) {
        if (farmer == null) {
            return null;
        }

        return FarmerDTO.builder()
                .id(farmer.getId())
                .name(farmer.getName())
                .phone(farmer.getPhoneNumber())
                .mainCrop(farmer.getMainCrop())
                .location(farmer.getLocation())
                .county(farmer.getCounty())
                .registeredAt(farmer.getRegisteredAt())
                .isVerified(farmer.getIsVerified())
                .isActive(farmer.getStatus() == FarmerStatus.ACTIVE)
                .build();
    }

    public Farmer toEntity(FarmerDTO dto, Farmer farmer) {
        if (dto == null) {
            return null;
        }

        farmer.setName(dto.getName());
        farmer.setPhoneNumber(dto.getPhone());
        farmer.setMainCrop(dto.getMainCrop());
        farmer.setLocation(dto.getLocation());
        farmer.setCounty(dto.getCounty());
        farmer.setIsVerified(dto.getIsVerified());
        farmer.setStatus(Boolean.TRUE.equals(dto.getIsActive()) ? FarmerStatus.ACTIVE : FarmerStatus.INACTIVE);

        return farmer;
    }
}
