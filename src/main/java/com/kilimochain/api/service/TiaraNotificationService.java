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
public class TiaraNotificationService {

    private final RestTemplate restTemplate;

    @Value("${tiara.api-key}")
    private String apiKey;

    @Value("${tiara.shortcode}")
    private String shortcode;

    @Value("${tiara.sms-url}")
    private String smsUrl;

    public void sendSms(String phone, String message) {
        try {
            if (smsUrl == null || apiKey == null || shortcode == null) {
                log.warn("Tiara configuration incomplete. SMS not sent to {}", phone);
                return;
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
            headers.set("api-key", apiKey);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("to", phone);
            body.add("message", message);
            body.add("from", shortcode);

            HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    smsUrl, HttpMethod.POST, entity, String.class);

            log.info("SMS sent to {}: status={}", phone, response.getStatusCode());
        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", phone, e.getMessage());
        }
    }
}
