package com.kilimochain.api.payment;

import com.kilimochain.api.entity.BuyerRequest;
import com.kilimochain.api.entity.Transaction;
import com.kilimochain.api.enums.TransactionStatus;
import com.kilimochain.api.enums.AdminActivityType;
import com.kilimochain.api.exception.InvalidRequestException;
import com.kilimochain.api.exception.ResourceNotFoundException;
import com.kilimochain.api.repository.BuyerRequestRepository;
import com.kilimochain.api.repository.TransactionRepository;
import com.kilimochain.api.service.TiaraNotificationService;
import com.kilimochain.api.service.BuyerRequestService;
import com.kilimochain.api.service.AdminActivityLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MpesaService {

    private final TransactionRepository transactionRepository;
    private final BuyerRequestRepository buyerRequestRepository;
    private final BuyerRequestService buyerRequestService;
    private final TiaraNotificationService tiaraNotificationService;
    private final AdminActivityLogService adminActivityLogService;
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

    public String getAccessToken() {
        try {
            String credentials = Base64.getEncoder()
                    .encodeToString((consumerKey + ":" + consumerSecret).getBytes());

            HttpHeaders headers = new HttpHeaders();
            headers.set("Authorization", "Basic " + credentials);

            HttpEntity<Void> entity = new HttpEntity<>(headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    authUrl, HttpMethod.GET, entity, (Class<Map<String, Object>>) (Class<?>) Map.class);

            Map<String, Object> body = response.getBody();
            if (body == null) {
                throw new InvalidRequestException("Failed to get M-Pesa access token: empty response");
            }
            String token = (String) body.get("access_token");
            log.info("M-Pesa access token retrieved");
            return token;
        } catch (RestClientException e) {
            log.error("M-Pesa authentication failed: {}", e.getMessage());
            throw new InvalidRequestException("Failed to authenticate with M-Pesa API: " + e.getMessage());
        }
    }

    @Transactional
    public Map<String, Object> initiateStk(Long buyerRequestId, String phoneNumber) {
        BuyerRequest request = buyerRequestRepository.findById(buyerRequestId)
                .orElseThrow(() -> new ResourceNotFoundException("BuyerRequest not found: " + buyerRequestId));

        try {
            String formattedPhone = formatPhoneNumber(phoneNumber);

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
            body.put("PartyA", formattedPhone);
            body.put("PartyB", shortcode);
            body.put("PhoneNumber", formattedPhone);
            body.put("CallBackURL", callbackUrl);
            body.put("AccountReference", "KilimoChain-" + buyerRequestId);
            body.put("TransactionDesc", "Payment for harvest");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    stkUrl, HttpMethod.POST, entity, (Class<Map<String, Object>>) (Class<?>) Map.class);

            Map<String, Object> responseBody = response.getBody();
            if (responseBody == null) {
                throw new InvalidRequestException("Failed to initiate M-Pesa STK push: empty response");
            }

            // Store CheckoutRequestID so we can match the callback later
            String checkoutRequestId = (String) responseBody.get("CheckoutRequestID");

            Transaction tx = new Transaction();
            tx.setBuyerRequest(request);
            tx.setAmount(request.getTotalAmount());
            tx.setStatus(TransactionStatus.PENDING);
            tx.setMpesaReference(checkoutRequestId);
            Transaction saved = transactionRepository.save(tx);

            String buyerName = request.getBuyer().getName();
            String farmerName = request.getHarvest().getFarmer().getPhoneNumber();
            adminActivityLogService.logActivity("system", AdminActivityType.TRANSACTION_INITIATED,
                    String.format("Payment initiated - Buyer: %s, Amount: KES %s, Status: PENDING",
                            buyerName, request.getTotalAmount()),
                    "Transaction", saved.getId(),
                    String.format("{\"buyerId\": %d, \"farmerId\": %s, \"harvestId\": %d, \"amount\": %s}",
                            request.getBuyer().getId(), farmerName, request.getHarvest().getId(), request.getTotalAmount()));

            log.info("STK Push initiated for buyerRequest: {} phone: {} checkoutId: {}",
                    buyerRequestId, formattedPhone, checkoutRequestId);
            return responseBody;
        } catch (RestClientException e) {
            log.error("M-Pesa STK push failed: {}", e.getMessage());
            throw new InvalidRequestException("Failed to initiate M-Pesa payment: " + e.getMessage());
        }
    }

    @Transactional
    public void processCallback(Map<String, Object> payload) {
        try {
            Map<String, Object> stkCallback = (Map<String, Object>)
                    ((Map<String, Object>) payload.get("Body")).get("stkCallback");

            int resultCode = (int) stkCallback.get("ResultCode");
            String checkoutRequestId = (String) stkCallback.get("CheckoutRequestID");

            if (resultCode != 0) {
                log.warn("M-Pesa STK failed. ResultCode: {} CheckoutId: {}", resultCode, checkoutRequestId);
                Transaction failedTx = transactionRepository.findByMpesaReference(checkoutRequestId).orElse(null);
                if (failedTx != null) {
                    adminActivityLogService.logActivity("system", AdminActivityType.TRANSACTION_FAILED,
                            String.format("Payment failed - Transaction ID: %d, Result Code: %d", failedTx.getId(), resultCode),
                            "Transaction", failedTx.getId(),
                            String.format("{\"resultCode\": %d, \"checkoutId\": \"%s\"}", resultCode, checkoutRequestId));
                }
                return;
            }

            // Idempotency: find transaction by the CheckoutRequestID we stored
            Transaction tx = transactionRepository.findByMpesaReference(checkoutRequestId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "No pending transaction found for checkoutId: " + checkoutRequestId));

            if (tx.getStatus() == TransactionStatus.COMPLETED) {
                log.info("Duplicate callback ignored for checkoutId: {}", checkoutRequestId);
                return;
            }

            // Extract receipt number and amount from callback metadata
            Map<String, Object> metadata = (Map<String, Object>) stkCallback.get("CallbackMetadata");
            List<Map<String, Object>> items = (List<Map<String, Object>>) metadata.get("Item");

            String mpesaRef = null;
            BigDecimal amount = null;
            for (Map<String, Object> item : items) {
                String name = (String) item.get("Name");
                if ("MpesaReceiptNumber".equals(name)) mpesaRef = (String) item.get("Value");
                if ("Amount".equals(name)) amount = new BigDecimal(item.get("Value").toString());
            }

            // Update transaction with real receipt number
            tx.setMpesaReference(mpesaRef);
            tx.setStatus(TransactionStatus.COMPLETED);
            tx.setCompletedAt(LocalDateTime.now());
            transactionRepository.save(tx);

            // Mark buyer request PAID and harvest SOLD
            buyerRequestService.markAsPaid(tx.getBuyerRequest().getId());

            BuyerRequest req = tx.getBuyerRequest();
            adminActivityLogService.logActivity("system", AdminActivityType.TRANSACTION_COMPLETED,
                    String.format("Payment completed - Buyer: %s, Farmer: %s, Amount: KES %s, M-Pesa Ref: %s",
                            req.getBuyer().getName(), req.getHarvest().getFarmer().getPhoneNumber(),
                            (amount != null ? amount : tx.getAmount()), mpesaRef),
                    "Transaction", tx.getId(),
                    String.format("{\"mpesaRef\": \"%s\", \"amount\": %s, \"buyerId\": %d, \"farmerId\": %d}",
                            mpesaRef, (amount != null ? amount : tx.getAmount()),
                            req.getBuyer().getId(), req.getHarvest().getFarmer().getId()));

            // Notify farmer via SMS (AC05)
            notifyFarmer(tx, mpesaRef, amount);

            log.info("M-Pesa payment completed. Ref: {}", mpesaRef);
        } catch (Exception e) {
            log.error("Error processing M-Pesa callback: {}", e.getMessage(), e);
        }
    }

    private String formatPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || phoneNumber.isEmpty()) {
            throw new InvalidRequestException("Phone number cannot be empty");
        }
        String cleaned = phoneNumber.replaceAll("\\s+", "");
        if (cleaned.startsWith("0")) {
            cleaned = cleaned.substring(1);
        }
        if (!cleaned.startsWith("254")) {
            cleaned = "254" + cleaned;
        }
        return cleaned;
    }

    private void notifyFarmer(Transaction tx, String mpesaRef, BigDecimal amount) {
        try {
            BuyerRequest req = tx.getBuyerRequest();
            String farmerPhone = req.getHarvest().getFarmer().getPhoneNumber();
            String buyerName = req.getBuyer().getName();
            String buyerPhone = req.getBuyer().getPhoneNumber();
            String amountStr = (amount != null ? amount : tx.getAmount()).toPlainString();

            String sms = String.format(
                    "Payment received! KES %s from %s (%s). MPesa Ref: %s. KilimoChain",
                    amountStr, buyerName, buyerPhone, mpesaRef);

            tiaraNotificationService.sendSms(farmerPhone, sms);
            log.info("Payment notification sent to farmer: {}", farmerPhone);
        } catch (Exception e) {
            log.error("Failed to notify farmer after payment: {}", e.getMessage());
        }
    }
}
