package com.gaelectronica.vault.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LoginRateLimitServiceTest {

    private LoginRateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        rateLimitService = new LoginRateLimitService();
        // Set fields via reflection
        try {
            var maxField = LoginRateLimitService.class.getDeclaredField("maxAttempts");
            maxField.setAccessible(true);
            maxField.setInt(rateLimitService, 3);

            var windowField = LoginRateLimitService.class.getDeclaredField("windowMinutes");
            windowField.setAccessible(true);
            windowField.setInt(rateLimitService, 5);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void isRateLimited_shouldReturnFalseForNewIp() {
        assertThat(rateLimitService.isRateLimited("192.168.1.1")).isFalse();
    }

    @Test
    void isRateLimited_shouldReturnTrueAfterMaxAttempts() {
        String ip = "192.168.1.2";

        rateLimitService.recordFailedAttempt(ip);
        rateLimitService.recordFailedAttempt(ip);
        rateLimitService.recordFailedAttempt(ip);

        assertThat(rateLimitService.isRateLimited(ip)).isTrue();
    }

    @Test
    void isRateLimited_shouldReturnFalseBeforeMaxAttempts() {
        String ip = "192.168.1.3";

        rateLimitService.recordFailedAttempt(ip);
        rateLimitService.recordFailedAttempt(ip);

        assertThat(rateLimitService.isRateLimited(ip)).isFalse();
    }

    @Test
    void resetAttempts_shouldClearAttemptsForIp() {
        String ip = "192.168.1.4";

        rateLimitService.recordFailedAttempt(ip);
        rateLimitService.recordFailedAttempt(ip);
        rateLimitService.recordFailedAttempt(ip);

        assertThat(rateLimitService.isRateLimited(ip)).isTrue();

        rateLimitService.resetAttempts(ip);

        assertThat(rateLimitService.isRateLimited(ip)).isFalse();
    }

    @Test
    void getRateLimitInfo_shouldReturnCorrectInfo() {
        String ip = "192.168.1.5";

        rateLimitService.recordFailedAttempt(ip);
        rateLimitService.recordFailedAttempt(ip);

        var info = rateLimitService.getRateLimitInfo(ip);

        assertThat(info.attempts()).isEqualTo(2);
        assertThat(info.maxAttempts()).isEqualTo(3);
        assertThat(info.retryAfterSeconds()).isGreaterThan(0);
    }

    @Test
    void getRateLimitInfo_shouldReturnZeroForUnknownIp() {
        var info = rateLimitService.getRateLimitInfo("unknown");

        assertThat(info.attempts()).isEqualTo(0);
        assertThat(info.maxAttempts()).isEqualTo(3);
        assertThat(info.retryAfterSeconds()).isEqualTo(0);
    }

    @Test
    void recordFailedAttempt_shouldTrackMultipleIpsIndependently() {
        String ip1 = "192.168.1.10";
        String ip2 = "192.168.1.20";

        rateLimitService.recordFailedAttempt(ip1);
        rateLimitService.recordFailedAttempt(ip1);
        rateLimitService.recordFailedAttempt(ip1);

        assertThat(rateLimitService.isRateLimited(ip1)).isTrue();
        assertThat(rateLimitService.isRateLimited(ip2)).isFalse();
    }

    @Test
    void getRateLimitInfo_shouldReturnRemainingAttempts() {
        String ip = "192.168.1.6";

        rateLimitService.recordFailedAttempt(ip);

        var info = rateLimitService.getRateLimitInfo(ip);

        assertThat(info.attempts()).isEqualTo(1);
        assertThat(info.maxAttempts() - info.attempts()).isEqualTo(2);
    }

    @Test
    void cleanup_shouldRemoveOldEntries() {
        String ip = "192.168.1.7";
        
        // Add many entries
        for (int i = 0; i < 1001; i++) {
            rateLimitService.recordFailedAttempt("ip-" + i);
        }

        // Trigger cleanup by accessing rate limit
        rateLimitService.isRateLimited(ip);

        // Should still work
        assertThat(rateLimitService.isRateLimited(ip)).isFalse();
    }
}
