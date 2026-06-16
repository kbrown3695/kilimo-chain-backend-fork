package com.kilimochain.api.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
@Slf4j
public class AfricasTalkingService {

    private final RestTemplate restTemplate;

    @Value("${at.api-key}")
    private String apiKey;

    @Value("${at.username}")
    private String username;

    @Value("${at.shortcode}")
    private String shortcode;

    private static final String AT_SMS_URL = "https://api.africastalking.com/version1/messaging";

    public void sendSms(String phone, String message) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("apiKey", apiKey);
            headers.set("Accept", "application/json");

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("username", username);
            body.add("to", phone);
            body.add("message", message);
            body.add("from", shortcode);

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    AT_SMS_URL, HttpMethod.POST, entity, String.class);

            log.info("SMS sent to {}: status={}", phone, response.getStatusCode());
        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", phone, e.getMessage());
        }
    }
}
