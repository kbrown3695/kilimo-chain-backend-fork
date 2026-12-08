package com.kilimochain.api.dto;

import lombok.Data;

@Data
public class TwoFactorValidateRequest {
    private String tempToken;
    private String code;
}