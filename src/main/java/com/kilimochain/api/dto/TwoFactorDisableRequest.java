package com.kilimochain.api.dto;

import lombok.Data;

@Data
public class TwoFactorDisableRequest {
    private String password;
    private String code; // either TOTP or backup code
}