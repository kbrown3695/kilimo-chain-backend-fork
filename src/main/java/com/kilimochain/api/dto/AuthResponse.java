// ── dto/AuthResponse.java ─────────────────────────────────────────
package com.kilimochain.api.dto;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class AuthResponse {
    private Long id;
    private String token;
    private String email;
    private String role;
    private String name;
}
