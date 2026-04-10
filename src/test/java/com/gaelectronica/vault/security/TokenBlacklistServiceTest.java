package com.gaelectronica.vault.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TokenBlacklistServiceTest {

    private TokenBlacklistService tokenBlacklistService;

    @BeforeEach
    void setUp() {
        tokenBlacklistService = new TokenBlacklistService();
    }

    @Test
    void blacklistToken_shouldAddTokenToBlacklist() {
        String token = "test-token";
        long expiry = System.currentTimeMillis() + 3600000L; // 1 hour from now

        tokenBlacklistService.blacklistToken(token, expiry);

        assertThat(tokenBlacklistService.isBlacklisted(token)).isTrue();
    }

    @Test
    void isBlacklisted_shouldReturnFalseForUnknownToken() {
        assertThat(tokenBlacklistService.isBlacklisted("unknown-token")).isFalse();
    }

    @Test
    void isBlacklisted_shouldReturnFalseForExpiredToken() {
        String token = "expired-token";
        long expiry = System.currentTimeMillis() - 1000L; // 1 second ago

        tokenBlacklistService.blacklistToken(token, expiry);

        assertThat(tokenBlacklistService.isBlacklisted(token)).isFalse();
    }

    @Test
    void cleanup_shouldRemoveExpiredTokens() {
        String validToken = "valid-token";
        String expiredToken = "expired-token";

        tokenBlacklistService.blacklistToken(validToken, System.currentTimeMillis() + 3600000L);
        tokenBlacklistService.blacklistToken(expiredToken, System.currentTimeMillis() - 1000L);

        assertThat(tokenBlacklistService.isBlacklisted(validToken)).isTrue();
        assertThat(tokenBlacklistService.isBlacklisted(expiredToken)).isFalse();
    }

    @Test
    void blacklistToken_shouldKeepMultipleTokens() {
        String token1 = "token-1";
        String token2 = "token-2";
        long expiry = System.currentTimeMillis() + 3600000L;

        tokenBlacklistService.blacklistToken(token1, expiry);
        tokenBlacklistService.blacklistToken(token2, expiry);

        assertThat(tokenBlacklistService.isBlacklisted(token1)).isTrue();
        assertThat(tokenBlacklistService.isBlacklisted(token2)).isTrue();
    }
}
