package com.kilimochain.api.service;

public interface UssdService {
    String processRequest(String sessionId, String serviceCode, String msisdn, String input);
}
