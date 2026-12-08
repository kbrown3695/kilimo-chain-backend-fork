package com.kilimochain.api.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.util.Date;
import java.util.UUID;

@Component
@Slf4j
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiry-ms}")
    private long expiryMs;

    @Value("${jwt.refresh-expiry-ms:604800000}") // 7 days default
    private long refreshExpiryMs;

    @Value("${jwt.clock-skew-seconds:30}") // tolerate drift
    private long clockSkewSeconds;

    @Value("${app.2fa.temp-token-expiry-ms:300000}")
    private long tempExpiryMs;

    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes());
    }

    // ── Access token ────────────────────────────────────
    public String generateToken(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("type", "access") // distinguishes from refresh
                .claim("pending2fa", false)
                .id(UUID.randomUUID().toString()) // jti, useful for revocation
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiryMs))
                .signWith(getSigningKey())
                .compact();
    }

    // ── Temp token (password OK, awaiting 2FA) ───────────
    public String generateTempToken(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("type", "temp2fa") 
                .claim("pending2fa", true)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + tempExpiryMs))
                .signWith(getSigningKey())
                .compact();
    }

    // ── Refresh token ────────────────────────────────────
    public String generateRefreshToken(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("type", "refresh") // JwtFilter must reject this as access
                .id(UUID.randomUUID().toString()) // jti, stored in DB for rotation
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + refreshExpiryMs))
                .signWith(getSigningKey())
                .compact();
    }

    // ── Claim extraction ────────────────────────────────
    public String extractEmail(String token) {
        return parseClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return (String) parseClaims(token).get("role");
    }

    public String extractTokenType(String token) {
        return (String) parseClaims(token).get("type");
    }

    public String extractJti(String token) {
        return parseClaims(token).getId();
    }

    public Date extractExpiration(String token) {
        return parseClaims(token).getExpiration();
    }

    /** Returns true if this token was issued as a 2FA-pending token. */
    public boolean isPendingTwoFactor(String token) {
        try {
            Object v = parseClaims(token).get("pending2fa");
            return Boolean.TRUE.equals(v);
        } catch (Exception e) {
            return false;
        }
    }

    // ── Validation ──────────────────────────────────────
    public boolean isTokenValid(String token) {
        try {
            parseClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.warn("Invalid JWT token: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Public parse for callers (e.g. JwtFilter) that need to distinguish
     * "expired" from "malformed" from "not present".
     * Throws — caller is expected to catch ExpiredJwtException / JwtException.
     */
    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .setAllowedClockSkewSeconds(clockSkewSeconds) 
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}