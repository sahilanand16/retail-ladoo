package com.maakehaathkeladdu.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** PIN login that hands out short-lived tokens, with a simple per-IP lockout against guessing. */
@Service
@RequiredArgsConstructor
public class AdminAuthService {

    private static final Duration TOKEN_TTL = Duration.ofHours(8);
    private static final Duration LOCKOUT = Duration.ofMinutes(5);
    private static final int MAX_ATTEMPTS = 5;

    private final SettingsService settings;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Instant> tokens = new ConcurrentHashMap<>();
    private final Map<String, Attempt> attempts = new HashMap<>();

    private static final class Attempt {
        int failures;
        Instant lockedUntil;
    }

    public synchronized String login(String pin, String clientIp) {
        Attempt a = attempts.computeIfAbsent(clientIp, k -> new Attempt());
        if (a.lockedUntil != null && Instant.now().isBefore(a.lockedUntil)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many wrong attempts. Try again in a few minutes.");
        }
        if (!settings.pinMatches(pin)) {
            if (++a.failures >= MAX_ATTEMPTS) {
                a.lockedUntil = Instant.now().plus(LOCKOUT);
                a.failures = 0;
            }
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Incorrect PIN");
        }
        attempts.remove(clientIp);
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokens.put(token, Instant.now().plus(TOKEN_TTL));
        return token;
    }

    public boolean isValid(String token) {
        if (token == null || token.isBlank()) return false;
        Instant expiry = tokens.get(token);
        if (expiry == null) return false;
        if (Instant.now().isAfter(expiry)) {
            tokens.remove(token);
            return false;
        }
        return true;
    }

    public void logout(String token) {
        if (token != null) tokens.remove(token);
    }
}
