package com.kilimochain.api.service;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class UssdSessionStore {

    public static class Session {
        public String flow = "";
        public int    step = 0;
        public final Map<String, String> data = new LinkedHashMap<>();

        public void reset() {
            flow = "";
            step = 0;
            data.clear();
        }
    }

    private final ConcurrentHashMap<String, Session> store = new ConcurrentHashMap<>();

    public Session get(String sessionId) {
        return store.computeIfAbsent(sessionId, k -> new Session());
    }

    public void end(String sessionId) {
        store.remove(sessionId);
    }
}
