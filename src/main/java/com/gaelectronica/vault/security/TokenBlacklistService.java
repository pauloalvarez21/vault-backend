package com.gaelectronica.vault.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class TokenBlacklistService {

    private final Map<String, Long> blacklist = new ConcurrentHashMap<>();

    public void blacklistToken(String token, long expiryMillis) {
        cleanup();
        blacklist.put(token, expiryMillis);
    }

    public boolean isBlacklisted(String token) {
        cleanup();
        return blacklist.containsKey(token);
    }

    private void cleanup() {
        long now = System.currentTimeMillis();
        blacklist.entrySet().removeIf(entry -> entry.getValue() <= now);
    }
}
