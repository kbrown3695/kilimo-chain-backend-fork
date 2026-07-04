package com.kilimochain.api.mapper;

import com.kilimochain.api.dto.HarvestDTO;
import com.kilimochain.api.entity.Harvest;
import org.springframework.stereotype.Component;

@Component
public class HarvestMapper {

    public HarvestDTO toDTO(Harvest harvest) {
        if (harvest == null) {
            return null;
        }

        return HarvestDTO.builder()
                .id(harvest.getId())
                .farmerId(harvest.getFarmer().getId())
                .farmerName(harvest.getFarmer().getName())
                .farmerPhone(harvest.getFarmer().getPhoneNumber())
                .cropName(harvest.getCropName())
                .category(harvest.getCategory())
                .quantity(harvest.getQuantity())
                .unit(harvest.getUnit())
                .pricePerUnit(harvest.getPricePerUnit())
                .pricePerKg(harvest.getPricePerKg())
                .quantityKg(harvest.getQuantityKg())
                .county(harvest.getCounty())
                .harvestDate(harvest.getHarvestDate())
                .status(harvest.getStatus())
                .listedAt(harvest.getListedAt())
                .build();
    }

    public Harvest toEntity(HarvestDTO dto, Harvest harvest) {
        if (dto == null) {
            return null;
        }

        harvest.setCropName(dto.getCropName());
        harvest.setCategory(dto.getCategory());
        harvest.setQuantity(dto.getQuantity());
        harvest.setUnit(dto.getUnit());
        harvest.setPricePerUnit(dto.getPricePerUnit());
        harvest.setPricePerKg(dto.getPricePerKg());
        harvest.setQuantityKg(dto.getQuantityKg());
        harvest.setCounty(dto.getCounty());
        harvest.setHarvestDate(dto.getHarvestDate());
        harvest.setStatus(dto.getStatus());

        return harvest;
    }
}
