package com.engage.auth.service;

import com.engage.common.exception.ApiException;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class LoginAttemptService {

    private static final int MAX_ATTEMPTS = 8;
    private static final long WINDOW_SECONDS = 15 * 60;

    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public void check(String key) {
        Attempt attempt = attempts.get(key);
        if (attempt == null) {
            return;
        }
        if (attempt.windowStart.plusSeconds(WINDOW_SECONDS).isBefore(Instant.now())) {
            attempts.remove(key);
            return;
        }
        if (attempt.count >= MAX_ATTEMPTS) {
            throw ApiException.rateLimited("Too many login attempts. Try again later.");
        }
    }

    public void recordFailure(String key) {
        attempts.compute(key, (ignored, current) -> {
            Instant now = Instant.now();
            if (current == null || current.windowStart.plusSeconds(WINDOW_SECONDS).isBefore(now)) {
                return new Attempt(1, now);
            }
            return new Attempt(current.count + 1, current.windowStart);
        });
    }

    public void reset(String key) {
        attempts.remove(key);
    }

    private record Attempt(int count, Instant windowStart) {
    }
}
