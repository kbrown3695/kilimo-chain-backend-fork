package com.kilimochain.api.mapper;

import com.kilimochain.api.dto.BuyerRequestDTO;
import com.kilimochain.api.entity.BuyerRequest;
import org.springframework.stereotype.Component;

@Component
public class BuyerRequestMapper {

    public BuyerRequestDTO toDTO(BuyerRequest buyerRequest) {
        if (buyerRequest == null) {
            return null;
        }

        return BuyerRequestDTO.builder()
                .id(buyerRequest.getId())
                .buyerId(buyerRequest.getBuyer().getId())
                .buyerName(buyerRequest.getBuyer().getName())
                .buyerEmail(buyerRequest.getBuyer().getEmail())
                .harvestId(buyerRequest.getHarvest().getId())
                .cropName(buyerRequest.getHarvest().getCropName())
                .farmerPhone(buyerRequest.getHarvest().getFarmer().getPhoneNumber())
                .quantityRequested(buyerRequest.getQuantityRequested())
                .unit(buyerRequest.getHarvest().getUnit())
                .totalAmount(buyerRequest.getTotalAmount())
                .status(buyerRequest.getStatus())
                .requestedAt(buyerRequest.getRequestedAt())
                .updatedAt(buyerRequest.getUpdatedAt())
                .build();
    }

    public BuyerRequest toEntity(BuyerRequestDTO dto, BuyerRequest buyerRequest) {
        if (dto == null) {
            return null;
        }

        buyerRequest.setQuantityRequested(dto.getQuantityRequested());
        buyerRequest.setTotalAmount(dto.getTotalAmount());
        buyerRequest.setStatus(dto.getStatus());

        return buyerRequest;
    }
}
