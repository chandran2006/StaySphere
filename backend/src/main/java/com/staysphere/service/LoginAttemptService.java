package com.staysphere.service;

import com.staysphere.exception.RateLimitException;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brute-force protection for {@code POST /api/auth/login}.
 *
 * <p>Keeps the timestamps of failed attempts per username/email in memory: after
 * five failures inside ten minutes the identifier is refused until the oldest
 * failure leaves the window. A successful sign-in clears the history. This is a
 * single-instance guard; a multi-instance deployment would move the same counter
 * into a shared store (for example Redis).</p>
 */
@Component
@Profile("!demo")
public class LoginAttemptService {

    static final int MAX_FAILURES = 5;
    static final Duration WINDOW = Duration.ofMinutes(10);

    private final Map<String, Deque<Instant>> failures = new ConcurrentHashMap<>();

    public void assertAllowed(String identifier) {
        Deque<Instant> attempts = failures.get(key(identifier));
        if (attempts == null) {
            return;
        }
        synchronized (attempts) {
            purge(attempts);
            if (attempts.size() >= MAX_FAILURES) {
                throw new RateLimitException(
                        "Too many failed sign-in attempts. Please wait a few minutes and try again.");
            }
        }
    }

    public void recordFailure(String identifier) {
        Deque<Instant> attempts = failures.computeIfAbsent(key(identifier), key -> new ArrayDeque<>());
        synchronized (attempts) {
            purge(attempts);
            attempts.addLast(Instant.now());
        }
    }

    public void clear(String identifier) {
        failures.remove(key(identifier));
    }

    private static void purge(Deque<Instant> attempts) {
        Instant cutoff = Instant.now().minus(WINDOW);
        while (!attempts.isEmpty() && attempts.peekFirst().isBefore(cutoff)) {
            attempts.pollFirst();
        }
    }

    private static String key(String identifier) {
        return identifier == null ? "" : identifier.trim().toLowerCase(Locale.ROOT);
    }
}
