    package com.kilimochain.api.service;

    import lombok.extern.slf4j.Slf4j;
    import org.springframework.scheduling.annotation.Scheduled;
    import org.springframework.stereotype.Component;

    import java.util.LinkedHashMap;
    import java.util.Map;
    import java.util.concurrent.ConcurrentHashMap;

    @Slf4j
    @Component
    public class UssdSessionStore {

        // 3 minutes — aligns with typical carrier-side USSD session timeout (182 s)
        private static final long SESSION_TIMEOUT_MS = 180_000;

        public static class Session {
            public String flow = "";
            public int    step = 0;
            public final Map<String, String> data = new LinkedHashMap<>();
            public volatile long lastAccessTime = System.currentTimeMillis();

            public void reset() {
                flow = "";
                step = 0;
                data.clear();
            }
        }

        private final ConcurrentHashMap<String, Session> store = new ConcurrentHashMap<>();

        public Session get(String sessionId) {
            Session session = store.computeIfAbsent(sessionId, k -> new Session());
            session.lastAccessTime = System.currentTimeMillis();
            return session;
        }

        public void end(String sessionId) {
            store.remove(sessionId);
        }

        @Scheduled(fixedDelay = 60_000)
        public void evictExpiredSessions() {
            long cutoff = System.currentTimeMillis() - SESSION_TIMEOUT_MS;
            int before = store.size();
            store.entrySet().removeIf(e -> e.getValue().lastAccessTime < cutoff);
            int removed = before - store.size();
            if (removed > 0) {
                log.debug("Evicted {} expired USSD session(s), {} remaining", removed, store.size());
            }
        }
    }
