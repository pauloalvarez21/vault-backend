package com.gaelectronica.vault.security;

import com.gaelectronica.vault.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        jwtTokenProvider = new JwtTokenProvider();
        // Set fields via reflection
        try {
            var secretField = JwtTokenProvider.class.getDeclaredField("jwtSecret");
            secretField.setAccessible(true);
            secretField.set(jwtTokenProvider, "ThisIsASecretKeyForTesting1234567890");

            var expirationField = JwtTokenProvider.class.getDeclaredField("jwtExpirationMs");
            expirationField.setAccessible(true);
            expirationField.setLong(jwtTokenProvider, 3600000L); // 1 hour
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        jwtTokenProvider.init();
    }

    @Test
    void generateToken_shouldCreateValidToken() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);
        user.setRole("ROLE_USER");

        String token = jwtTokenProvider.generateToken(user);

        assertThat(token).isNotNull();
        assertThat(token.split("\\.")).hasSize(3); // JWT has 3 parts
    }

    @Test
    void getUserIdFromToken_shouldReturnCorrectUserId() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(42L);
        user.setRole("ROLE_USER");

        String token = jwtTokenProvider.generateToken(user);
        Long userId = jwtTokenProvider.getUserIdFromToken(token);

        assertThat(userId).isEqualTo(42L);
    }

    @Test
    void validateToken_shouldReturnTrueForValidToken() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);
        user.setRole("ROLE_USER");

        String token = jwtTokenProvider.generateToken(user);

        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
    }

    @Test
    void validateToken_shouldReturnFalseForInvalidToken() {
        assertThat(jwtTokenProvider.validateToken("invalid-token")).isFalse();
    }

    @Test
    void getExpirationMillis_shouldReturnFutureTimestamp() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);
        user.setRole("ROLE_USER");

        String token = jwtTokenProvider.generateToken(user);
        long expiration = jwtTokenProvider.getExpirationMillis(token);

        assertThat(expiration).isGreaterThan(System.currentTimeMillis());
    }
}
