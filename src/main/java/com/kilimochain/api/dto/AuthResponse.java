package com.kilimochain.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {
    private Long id;
    private String token; // access token (or temp token when requires2fa=true)
    private String refreshToken; // NEW — null when requires2fa=true
    private Long expiresIn; // NEW — seconds until access token expires; null for temp token
    private String email;
    private String role;
    private String name;
    private Boolean requires2fa; // null/false on normal login, true when temp token issued
    private Boolean twoFactorEnabled; // reflect user's current 2FA state

    // Constructor for normal login (keeps old 5-arg call sites compiling)
    public AuthResponse(Long id, String token, String email, String role, String name) {
        this.id = id;
        this.token = token;
        this.refreshToken = null;
        this.expiresIn = null;
        this.email = email;
        this.role = role;
        this.name = name;
        this.requires2fa = false;
        this.twoFactorEnabled = false;
    }

    // Full success response (login without 2FA, 2FA validate success, refresh)
    public static AuthResponse of(Long id, String accessToken, String refreshToken, long expiresIn,
            String email, String role, String name,
            boolean requires2fa, boolean twoFactorEnabled) {
        AuthResponse r = new AuthResponse();
        r.setId(id);
        r.setToken(accessToken);
        r.setRefreshToken(refreshToken);
        r.setExpiresIn(expiresIn);
        r.setEmail(email);
        r.setRole(role);
        r.setName(name);
        r.setRequires2fa(requires2fa);
        r.setTwoFactorEnabled(twoFactorEnabled);
        return r;
    }

    public static AuthResponse pending2fa(Long id, String tempToken, String email,
            String role, String name) {
        AuthResponse r = new AuthResponse();
        r.setId(id);
        r.setToken(tempToken);
        r.setRefreshToken(null); // NEW — explicitly none for temp token
        r.setExpiresIn(null); // NEW
        r.setEmail(email);
        r.setRole(role);
        r.setName(name);
        r.setRequires2fa(true);
        r.setTwoFactorEnabled(true);
        return r;
    }
}