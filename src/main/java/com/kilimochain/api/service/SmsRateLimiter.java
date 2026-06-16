package com.kilimochain.api.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class SmsRateLimiter {

    private static final int MAX_PER_MINUTE = 10;
    private static final long WINDOW_MS = 60_000L;

    private final ConcurrentHashMap<String, ArrayDeque<Long>> window = new ConcurrentHashMap<>();

    public boolean isAllowed(String phone) {
        long now = System.currentTimeMillis();
        ArrayDeque<Long> times = window.computeIfAbsent(phone, k -> new ArrayDeque<>());
        synchronized (times) {
            while (!times.isEmpty() && now - times.peekFirst() >= WINDOW_MS) {
                times.pollFirst();
            }
            if (times.size() >= MAX_PER_MINUTE) {
                log.warn("Rate limit exceeded for phone: {}", phone);
                return false;
            }
            times.addLast(now);
            return true;
        }
    }
}
