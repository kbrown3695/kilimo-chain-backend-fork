package com.kilimochain.api.mapper;

import com.kilimochain.api.dto.TransactionDTO;
import com.kilimochain.api.entity.Transaction;
import org.springframework.stereotype.Component;

@Component
public class TransactionMapper {

    public TransactionDTO toDTO(Transaction transaction) {
        if (transaction == null) {
            return null;
        }

        return TransactionDTO.builder()
                .id(transaction.getId())
                .buyerRequestId(transaction.getBuyerRequest().getId())
                .mpesaReference(transaction.getMpesaReference())
                .amount(transaction.getAmount())
                .status(transaction.getStatus())
                .initiatedAt(transaction.getInitiatedAt())
                .completedAt(transaction.getCompletedAt())
                .build();
    }

    public Transaction toEntity(TransactionDTO dto, Transaction transaction) {
        if (dto == null) {
            return null;
        }

        transaction.setMpesaReference(dto.getMpesaReference());
        transaction.setAmount(dto.getAmount());
        transaction.setStatus(dto.getStatus());
        transaction.setCompletedAt(dto.getCompletedAt());

        return transaction;
    }
}
