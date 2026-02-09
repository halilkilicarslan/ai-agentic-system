package com.agenticsystem.app.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class DriftProtectionService {
    private static final int MAX_BURST = 3;
    private static final int WINDOW_SECONDS = 10;
    private static final int DEDUP_SECONDS = 60;

    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final Map<String, Instant> dedupMap = new ConcurrentHashMap<>();

    public void validateAndTrack(String runnerId, String dedupKey) {
        String counterKey = runnerId;
        WindowCounter counter = counters.computeIfAbsent(counterKey, key -> new WindowCounter());
        if (!counter.allow(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "drift endpoint backpressure");
        }

        if (dedupKey != null && !dedupKey.isBlank()) {
            Instant previous = dedupMap.put(dedupKey, Instant.now());
            if (previous != null && previous.plusSeconds(DEDUP_SECONDS).isAfter(Instant.now())) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "duplicate drift event in dedup window");
            }
        }
    }

    private static final class WindowCounter {
        private Instant windowStart = Instant.EPOCH;
        private int count = 0;

        synchronized boolean allow(Instant now) {
            if (windowStart.plusSeconds(WINDOW_SECONDS).isBefore(now)) {
                windowStart = now;
                count = 0;
            }
            count++;
            return count <= MAX_BURST;
        }
    }
}
