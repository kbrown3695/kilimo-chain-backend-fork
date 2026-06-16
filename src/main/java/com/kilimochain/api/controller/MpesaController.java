// ── payment/MpesaController.java ──────────────────────────────────
package com.kilimochain.api.controller;

import com.kilimochain.api.payment.MpesaService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/mpesa")
@RequiredArgsConstructor
@Slf4j
public class MpesaController {

    private final MpesaService mpesaService;

    // Initiate STK Push
    @PostMapping("/stk-push")
    public ResponseEntity<Map<String, Object>> stkPush(
            @RequestParam Long buyerRequestId,
            @RequestParam String phoneNumber) {
        log.info("POST /api/mpesa/stk-push - requestId: {} phone: {}", buyerRequestId, phoneNumber);
        return ResponseEntity.ok(mpesaService.initiateStk(buyerRequestId, phoneNumber));
    }

    // Safaricom callback (public endpoint)
    @PostMapping("/callback")
    public ResponseEntity<String> callback(@RequestBody Map<String, Object> payload) {
        log.info("POST /api/mpesa/callback received");
        mpesaService.processCallback(payload);
        return ResponseEntity.ok("OK");
    }
}
