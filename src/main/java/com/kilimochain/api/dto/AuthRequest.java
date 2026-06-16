// ── dto/AuthRequest.java ──────────────────────────────────────────
package com.kilimochain.api.dto;
 
import lombok.Data;
 
@Data
public class AuthRequest {
    private String email;
    private String password;
}