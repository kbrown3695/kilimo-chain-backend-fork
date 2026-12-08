package com.kilimochain.api.service;

import com.kilimochain.api.entity.RefreshToken;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
@Slf4j
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private static final int TOKEN_BYTES = 32; // 256 bits
    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repo;

    @Value("${jwt.refresh-expiry-ms:604800000}")
    private long refreshExpiryMs;

    // ── Issue ────────────────────────────────────────────────
    @Override
    @Transactional
    public String issue(String email, String userType) {
        String plaintext = newToken();
        String hash = sha256Hex(plaintext);

        LocalDateTime now = LocalDateTime.now();
        RefreshToken row = RefreshToken.builder()
                .tokenHash(hash)
                .userEmail(email)
                .userType(userType)
                .issuedAt(now)
                .expiresAt(now.plusNanos(refreshExpiryMs * 1_000_000L))
                .revoked(false)
                .build();
        repo.save(row);

        log.debug("Issued refresh token for {} ({}) expiring {}",
                email, userType, row.getExpiresAt());
        return plaintext;
    }

    // ── Rotate ───────────────────────────────────────────────
    @Override
    @Transactional
    public RotationResult rotate(String presentedToken) throws InvalidRequestException {
        String presentedHash = sha256Hex(presentedToken);
        RefreshToken row = repo.findByTokenHash(presentedHash)
                .orElseThrow(() -> new InvalidRequestException("invalid_refresh_token"));

        // Reuse of an already-rotated/revoked token = possible theft.
        if (row.isRevoked()) {
            log.warn("Refresh token reuse detected for {} — revoking all sessions",
                    row.getUserEmail());
            repo.revokeAllForUser(row.getUserEmail(), LocalDateTime.now());
            throw new InvalidRequestException("invalid_refresh_token");
        }
        if (!row.isActive()) {
            throw new InvalidRequestException("refresh_token_expired");
        }

        // Issue replacement
        String newPlaintext = newToken();
        String newHash = sha256Hex(newPlaintext);
        LocalDateTime now = LocalDateTime.now();

        RefreshToken replacement = RefreshToken.builder()
                .tokenHash(newHash)
                .userEmail(row.getUserEmail())
                .userType(row.getUserType())
                .issuedAt(now)
                .expiresAt(now.plusNanos(refreshExpiryMs * 1_000_000L))
                .revoked(false)
                .build();
        repo.save(replacement);

        // Revoke old, link to replacement
        row.setRevoked(true);
        row.setRevokedAt(now);
        row.setReplacedByHash(newHash);
        repo.save(row);

        log.debug("Rotated refresh token for {} ({})", row.getUserEmail(), row.getUserType());
        return new RotationResult(row.getUserEmail(), row.getUserType(), newPlaintext);
    }

    // ── Revoke ───────────────────────────────────────────────
    @Override
    @Transactional
    public void revoke(String presentedToken) {
        if (presentedToken == null || presentedToken.isBlank())
            return;
        repo.findByTokenHash(sha256Hex(presentedToken)).ifPresent(row -> {
            if (!row.isRevoked()) {
                row.setRevoked(true);
                row.setRevokedAt(LocalDateTime.now());
                repo.save(row);
            }
        });
    }

    @Override
    @Transactional
    public void revokeAllForUser(String email) {
        int n = repo.revokeAllForUser(email, LocalDateTime.now());
        if (n > 0)
            log.info("Revoked {} refresh token(s) for {}", n, email);
    }

    // ── Housekeeping ─────────────────────────────────────────
    /**
     * Purge expired rows nightly at 03:00. Keeps the table small without a TTL job.
     */
    @Scheduled(cron = "0 0 3 * * *")
    @Transactional
    public void purgeExpired() {
        int n = repo.deleteExpiredBefore(LocalDateTime.now().minusDays(1));
        if (n > 0)
            log.info("Purged {} expired refresh token(s)", n);
    }

    // ── Helpers ──────────────────────────────────────────────
    private static String newToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String sha256Hex(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }
}