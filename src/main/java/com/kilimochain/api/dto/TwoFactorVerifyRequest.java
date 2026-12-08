package com.kilimochain.api.dto;

import lombok.Data;

@Data
public class TwoFactorVerifyRequest {
    private String code;
}