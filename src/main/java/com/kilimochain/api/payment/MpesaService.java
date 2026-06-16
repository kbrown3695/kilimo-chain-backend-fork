// ── payment/MpesaService.java ─────────────────────────────────────
package com.kilimochain.api.payment;

import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.entity.Transaction;
import com.kilimochain.api.entity.Transaction.TransactionStatus;
import com.kilimochain.api.repository.BuyerRequestRepository;
import com.kilimochain.api.repository.TransactionRepository;
import com.kilimochain.api.service.BuyerRequestService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class MpesaService {

    private final TransactionRepository transactionRepository;
    private final BuyerRequestRepository buyerRequestRepository;
    private final BuyerRequestService buyerRequestService;
    private final RestTemplate restTemplate;

    @Value("${daraja.consumer-key}")
    private String consumerKey;

    @Value("${daraja.consumer-secret}")
    private String consumerSecret;

    @Value("${daraja.shortcode}")
    private String shortcode;

    @Value("${daraja.passkey}")
    private String passkey;

    @Value("${daraja.callback-url}")
    private String callbackUrl;

    @Value("${daraja.auth-url}")
    private String authUrl;

    @Value("${daraja.stk-url}")
    private String stkUrl;

    // ── Get OAuth token ───────────────────────────────────────────
    public String getAccessToken() {
        String credentials = Base64.getEncoder()
                .encodeToString((consumerKey + ":" + consumerSecret).getBytes());

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Basic " + credentials);

        HttpEntity<Void> entity = new HttpEntity<>(headers);
        ResponseEntity<Map> response = restTemplate.exchange(
                authUrl, HttpMethod.GET, entity, Map.class);

        String token = (String) response.getBody().get("access_token");
        log.info("M-Pesa access token retrieved");
        return token;
    }

    // ── Initiate STK Push ─────────────────────────────────────────
    @Transactional
    public Map<String, Object> initiateStk(Long buyerRequestId, String phoneNumber) {
        BuyerRequest request = buyerRequestRepository.findById(buyerRequestId)
                .orElseThrow(() -> new RuntimeException("BuyerRequest not found: " + buyerRequestId));

        String timestamp = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        String password = Base64.getEncoder().encodeToString(
                (shortcode + passkey + timestamp).getBytes());

        String token = getAccessToken();

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(token);

        Map<String, Object> body = new HashMap<>();
        body.put("BusinessShortCode", shortcode);
        body.put("Password", password);
        body.put("Timestamp", timestamp);
        body.put("TransactionType", "CustomerPayBillOnline");
        body.put("Amount", request.getTotalAmount().intValue());
        body.put("PartyA", phoneNumber);
        body.put("PartyB", shortcode);
        body.put("PhoneNumber", phoneNumber);
        body.put("CallBackURL", callbackUrl);
        body.put("AccountReference", "KilimoChain-" + buyerRequestId);
        body.put("TransactionDesc", "Payment for harvest");

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<Map> response = restTemplate.exchange(
                stkUrl, HttpMethod.POST, entity, Map.class);

        // Save pending transaction
        Transaction tx = new Transaction();
        tx.setBuyerRequest(request);
        tx.setAmount(request.getTotalAmount());
        tx.setStatus(TransactionStatus.PENDING);
        transactionRepository.save(tx);

        log.info("STK Push initiated for buyerRequest: {} phone: {}", buyerRequestId, phoneNumber);
        return response.getBody();
    }

    // ── Process M-Pesa callback ───────────────────────────────────
    @Transactional
    public void processCallback(Map<String, Object> payload) {
        try {
            Map<String, Object> body = (Map<String, Object>) ((Map<String, Object>) payload.get("Body"))
                    .get("stkCallback");

            int resultCode = (int) body.get("ResultCode");
            String checkoutRequestId = (String) body.get("CheckoutRequestID");

            if (resultCode == 0) {
                // Payment successful
                Map<String, Object> metadata = (Map<String, Object>) body.get("CallbackMetadata");
                java.util.List<Map<String, Object>> items = (java.util.List<Map<String, Object>>) metadata.get("Item");

                String mpesaRef = null;
                BigDecimal amount = null;

                for (Map<String, Object> item : items) {
                    String name = (String) item.get("Name");
                    if ("MpesaReceiptNumber".equals(name)) {
                        mpesaRef = (String) item.get("Value");
                    }
                    if ("Amount".equals(name)) {
                        amount = new BigDecimal(item.get("Value").toString());
                    }
                }

                // Update transaction
                Optional<Transaction> txOpt = transactionRepository
                        .findByMpesaReference(checkoutRequestId);

                if (txOpt.isEmpty()) {
                    // Find pending transaction and update
                    var pending = transactionRepository
                            .findByStatus(TransactionStatus.PENDING)
                            .stream().findFirst();

                    if (pending.isPresent()) {
                        Transaction tx = pending.get();
                        tx.setMpesaReference(mpesaRef);
                        tx.setStatus(TransactionStatus.COMPLETED);
                        tx.setCompletedAt(LocalDateTime.now());
                        transactionRepository.save(tx);

                        // Mark buyer request as PAID and harvest as SOLD
                        buyerRequestService.markAsPaid(tx.getBuyerRequest().getId());
                        log.info("M-Pesa payment completed. Ref: {}", mpesaRef);
                    }
                }
            } else {
                log.warn("M-Pesa STK Push failed. ResultCode: {}", resultCode);
            }
        } catch (Exception e) {
            log.error("Error processing M-Pesa callback: {}", e.getMessage());
        }
    }
}