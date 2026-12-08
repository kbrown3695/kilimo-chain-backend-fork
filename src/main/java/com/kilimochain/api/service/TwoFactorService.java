package com.kilimochain.api.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.kilimochain.api.dto.TwoFactorSetupResponse;
import com.kilimochain.api.entity.Admin;
import com.kilimochain.api.entity.Buyer;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.repository.AdminRepository;
import com.kilimochain.api.repository.BuyerRepository;
import dev.samstevens.totp.code.*;
import dev.samstevens.totp.secret.DefaultSecretGenerator;
import dev.samstevens.totp.secret.SecretGenerator;
import dev.samstevens.totp.time.SystemTimeProvider;
import dev.samstevens.totp.time.TimeProvider;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class TwoFactorService {

    private final BuyerRepository buyerRepository;
    private final AdminRepository adminRepository;
    private final TwoFactorEncryption encryption;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.2fa.issuer}")
    private String issuer;

    @Value("${app.2fa.backup-code-count}")
    private int backupCodeCount;

    private final SecretGenerator secretGenerator = new DefaultSecretGenerator();
    private final TimeProvider timeProvider = new SystemTimeProvider();
    private final CodeGenerator codeGenerator = new DefaultCodeGenerator();
    private final CodeVerifier codeVerifier = new DefaultCodeVerifier(codeGenerator, timeProvider) {{
    setAllowedTimePeriodDiscrepancy(1);
}};

    // ── SETUP ────────────────────────────────────────────────────
    @Transactional
    public TwoFactorSetupResponse startSetupForBuyer(Long buyerId) {
        Buyer buyer = buyerRepository.findById(buyerId)
                .orElseThrow(() -> new InvalidRequestException("Buyer not found"));
        return startSetup(buyer.getEmail(), buyer.getTwoFactorSecret(), s -> {
            buyer.setTwoFactorSecret(s);
            buyerRepository.save(buyer);
        });
    }

    @Transactional
    public TwoFactorSetupResponse startSetupForAdmin(Long adminId) {
        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new InvalidRequestException("Admin not found"));
        return startSetup(admin.getEmail(), admin.getTwoFactorSecret(), s -> {
            admin.setTwoFactorSecret(s);
            adminRepository.save(admin);
        });
    }

    private TwoFactorSetupResponse startSetup(String email, String existingEncrypted,
            java.util.function.Consumer<String> saveEncrypted) {
        String secret;
        if (existingEncrypted != null) {
            // Reuse the already-stored secret — do not regenerate, do not overwrite.
            secret = encryption.decrypt(existingEncrypted);
        } else {
            secret = secretGenerator.generate(); // Base32
            saveEncrypted.accept(encryption.encrypt(secret)); // persist only on first setup
        }

        String otpauth = String.format(
                "otpauth://totp/%s:%s?secret=%s&issuer=%s&algorithm=SHA1&digits=6&period=30",
                issuer, email, secret, issuer);

        String qr = renderQrDataUri(otpauth);
        return new TwoFactorSetupResponse(secret, qr, otpauth);
    }

    private String renderQrDataUri(String content) {
        try {
            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 300, 300);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        } catch (Exception e) {
            throw new IllegalStateException("QR generation failed", e);
        }
    }

    // ── VERIFY (first-time enable) ───────────────────────────────
    @Transactional
    public List<String> verifyAndEnableForBuyer(Long buyerId, String code) {
        Buyer buyer = buyerRepository.findById(buyerId)
                .orElseThrow(() -> new InvalidRequestException("Buyer not found"));
        if (buyer.getTwoFactorSecret() == null) {
            throw new InvalidRequestException("Run setup first");
        }
        String secret = encryption.decrypt(buyer.getTwoFactorSecret());
        if (!codeVerifier.isValidCode(secret, code)) {
            throw new InvalidRequestException("Invalid code");
        }
        List<String> plaintextBackupCodes = generateBackupCodes();
        buyer.setTwoFactorBackupCodes(hashBackupCodes(plaintextBackupCodes));
        buyer.setTwoFactorEnabled(true);
        buyer.setTwoFactorConfirmedAt(LocalDateTime.now());
        buyerRepository.save(buyer);
        log.info("2FA enabled for buyer {}", buyer.getEmail());
        return plaintextBackupCodes;
    }

    @Transactional
    public List<String> verifyAndEnableForAdmin(Long adminId, String code) {
        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new InvalidRequestException("Admin not found"));
        if (admin.getTwoFactorSecret() == null) {
            throw new InvalidRequestException("Run setup first");
        }
        String secret = encryption.decrypt(admin.getTwoFactorSecret());
        if (!codeVerifier.isValidCode(secret, code)) {
            throw new InvalidRequestException("Invalid code");
        }
        List<String> plaintextBackupCodes = generateBackupCodes();
        admin.setTwoFactorBackupCodes(hashBackupCodes(plaintextBackupCodes));
        admin.setTwoFactorEnabled(true);
        admin.setTwoFactorConfirmedAt(LocalDateTime.now());
        adminRepository.save(admin);
        log.info("2FA enabled for admin {}", admin.getEmail());
        return plaintextBackupCodes;
    }

    // ── VALIDATE (during login) ──────────────────────────────────
    public boolean validateBuyerCode(Buyer buyer, String code) {
        if (!buyer.isTwoFactorEnabled() || buyer.getTwoFactorSecret() == null)
            return false;
        String secret = encryption.decrypt(buyer.getTwoFactorSecret());

        // Try TOTP first
        if (codeVerifier.isValidCode(secret, code))
            return true;

        // Try backup code
        return tryConsumeBackupCode(buyer, code);
    }

    public boolean validateAdminCode(Admin admin, String code) {
        if (!admin.isTwoFactorEnabled() || admin.getTwoFactorSecret() == null)
            return false;
        String secret = encryption.decrypt(admin.getTwoFactorSecret());
        if (codeVerifier.isValidCode(secret, code))
            return true;
        return tryConsumeBackupCode(admin, code);
    }

    // ── DISABLE ──────────────────────────────────────────────────
    @Transactional
    public void disableForBuyer(Long buyerId) {
        Buyer buyer = buyerRepository.findById(buyerId)
                .orElseThrow(() -> new InvalidRequestException("Buyer not found"));
        buyer.setTwoFactorEnabled(false);
        buyer.setTwoFactorSecret(null);
        buyer.setTwoFactorBackupCodes(null);
        buyer.setTwoFactorConfirmedAt(null);
        buyerRepository.save(buyer);
    }

    @Transactional
    public void disableForAdmin(Long adminId) {
        Admin admin = adminRepository.findById(adminId)
                .orElseThrow(() -> new InvalidRequestException("Admin not found"));
        admin.setTwoFactorEnabled(false);
        admin.setTwoFactorSecret(null);
        admin.setTwoFactorBackupCodes(null);
        admin.setTwoFactorConfirmedAt(null);
        adminRepository.save(admin);
    }

    // ── Backup codes ─────────────────────────────────────────────
    private List<String> generateBackupCodes() {
        SecureRandom rnd = new SecureRandom();
        List<String> codes = new ArrayList<>(backupCodeCount);
        for (int i = 0; i < backupCodeCount; i++) {
            codes.add(String.format("%08d", rnd.nextInt(100_000_000)));
        }
        return codes;
    }

    private String hashBackupCodes(List<String> plaintext) {
        return plaintext.stream()
                .map(passwordEncoder::encode)
                .reduce((a, b) -> a + "," + b)
                .orElse("");
    }

    private boolean tryConsumeBackupCode(Buyer buyer, String code) {
        String stored = buyer.getTwoFactorBackupCodes();
        if (stored == null || stored.isBlank())
            return false;
        String[] hashes = stored.split(",");
        for (int i = 0; i < hashes.length; i++) {
            if (passwordEncoder.matches(code, hashes[i])) {
                hashes[i] = ""; // burn the used code
                buyer.setTwoFactorBackupCodes(String.join(",", hashes));
                buyerRepository.save(buyer);
                return true;
            }
        }
        return false;
    }

    private boolean tryConsumeBackupCode(Admin admin, String code) {
        String stored = admin.getTwoFactorBackupCodes();
        if (stored == null || stored.isBlank())
            return false;
        String[] hashes = stored.split(",");
        for (int i = 0; i < hashes.length; i++) {
            if (passwordEncoder.matches(code, hashes[i])) {
                hashes[i] = "";
                admin.setTwoFactorBackupCodes(String.join(",", hashes));
                adminRepository.save(admin);
                return true;
            }
        }
        return false;
    }
}