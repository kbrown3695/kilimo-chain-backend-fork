package com.kilimochain.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TwoFactorSetupResponse {
    private String secret; // Base32 — for manual entry
    private String qrCodeDataUri; // data:image/png;base64,...
    private String otpauthUrl; // otpauth://totp/...
}