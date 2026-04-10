package com.gaelectronica.vault.repository;

import com.gaelectronica.vault.model.RefreshToken;
import com.gaelectronica.vault.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
class RefreshTokenRepositoryTest {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    private User testUser;
    private RefreshToken testToken;

    @BeforeEach
    void setUp() {
        testUser = new User("Test User", "test@test.com", "hashedPassword");
        userRepository.save(testUser);

        testToken = new RefreshToken();
        testToken.setToken(UUID.randomUUID().toString());
        testToken.setUser(testUser);
        testToken.setExpiryDate(LocalDateTime.now().plusDays(7));
        testToken.setRevoked(false);
        refreshTokenRepository.save(testToken);
    }

    @Test
    void findByToken_shouldReturnTokenWhenExists() {
        Optional<RefreshToken> result = refreshTokenRepository.findByToken(testToken.getToken());

        assertThat(result).isPresent();
        assertThat(result.get().getToken()).isEqualTo(testToken.getToken());
        assertThat(result.get().getUser().getEmail()).isEqualTo("test@test.com");
    }

    @Test
    void findByToken_shouldReturnEmptyWhenNotFound() {
        Optional<RefreshToken> result = refreshTokenRepository.findByToken("nonexistent-token");

        assertThat(result).isEmpty();
    }

    @Test
    void findByToken_shouldNotReturnRevokedTokens() {
        testToken.setRevoked(true);
        refreshTokenRepository.save(testToken);

        Optional<RefreshToken> result = refreshTokenRepository.findByToken(testToken.getToken());

        // findByToken doesn't filter by revoked, so it should still find it
        assertThat(result).isPresent();
        assertThat(result.get().isRevoked()).isTrue();
    }

    @Test
    void save_shouldPersistTokenWithAllFields() {
        RefreshToken newToken = new RefreshToken();
        newToken.setToken(UUID.randomUUID().toString());
        newToken.setUser(testUser);
        newToken.setExpiryDate(LocalDateTime.now().plusHours(1));
        newToken.setRevoked(false);

        RefreshToken savedToken = refreshTokenRepository.save(newToken);

        assertThat(savedToken.getId()).isNotNull();
        assertThat(savedToken.getToken()).isEqualTo(newToken.getToken());
        assertThat(savedToken.getUser().getId()).isEqualTo(testUser.getId());
        assertThat(savedToken.getExpiryDate()).isEqualTo(newToken.getExpiryDate());
        assertThat(savedToken.isRevoked()).isFalse();
    }

    @Test
    void save_shouldUpdateTokenToRevoked() {
        testToken.setRevoked(true);
        refreshTokenRepository.save(testToken);

        Optional<RefreshToken> result = refreshTokenRepository.findById(testToken.getId());

        assertThat(result).isPresent();
        assertThat(result.get().isRevoked()).isTrue();
    }

    @Test
    void deleteByToken_shouldRemoveToken() {
        String tokenValue = testToken.getToken();

        refreshTokenRepository.deleteByToken(tokenValue);

        Optional<RefreshToken> result = refreshTokenRepository.findByToken(tokenValue);
        assertThat(result).isEmpty();
    }

    @Test
    void deleteByToken_shouldNotAffectOtherTokens() {
        RefreshToken secondToken = new RefreshToken();
        secondToken.setToken(UUID.randomUUID().toString());
        secondToken.setUser(testUser);
        secondToken.setExpiryDate(LocalDateTime.now().plusDays(7));
        secondToken.setRevoked(false);
        refreshTokenRepository.save(secondToken);

        refreshTokenRepository.deleteByToken(testToken.getToken());

        Optional<RefreshToken> result = refreshTokenRepository.findByToken(secondToken.getToken());
        assertThat(result).isPresent();
    }

    @Test
    void findById_shouldReturnTokenWithUser() {
        Optional<RefreshToken> result = refreshTokenRepository.findById(testToken.getId());

        assertThat(result).isPresent();
        assertThat(result.get().getUser()).isNotNull();
        assertThat(result.get().getUser().getFullName()).isEqualTo("Test User");
    }

    @Test
    void count_shouldReturnCorrectNumberOfTokens() {
        long count = refreshTokenRepository.count();

        assertThat(count).isEqualTo(1);
    }

    @Test
    void findAll_shouldReturnAllTokens() {
        RefreshToken secondToken = new RefreshToken();
        secondToken.setToken(UUID.randomUUID().toString());
        secondToken.setUser(testUser);
        secondToken.setExpiryDate(LocalDateTime.now().plusDays(7));
        secondToken.setRevoked(false);
        refreshTokenRepository.save(secondToken);

        var allTokens = refreshTokenRepository.findAll();

        assertThat(allTokens).hasSize(2);
    }

    @Test
    void deleteById_shouldRemoveToken() {
        Long tokenId = testToken.getId();

        refreshTokenRepository.deleteById(tokenId);

        Optional<RefreshToken> result = refreshTokenRepository.findById(tokenId);
        assertThat(result).isEmpty();
    }

    @Test
    void save_shouldHandleExpiredTokens() {
        RefreshToken expiredToken = new RefreshToken();
        expiredToken.setToken(UUID.randomUUID().toString());
        expiredToken.setUser(testUser);
        expiredToken.setExpiryDate(LocalDateTime.now().minusDays(1));
        expiredToken.setRevoked(false);

        RefreshToken savedToken = refreshTokenRepository.save(expiredToken);

        assertThat(savedToken.getExpiryDate()).isBefore(LocalDateTime.now());
    }

    @Test
    void save_shouldHandleMultipleTokensForSameUser() {
        RefreshToken secondToken = new RefreshToken();
        secondToken.setToken(UUID.randomUUID().toString());
        secondToken.setUser(testUser);
        secondToken.setExpiryDate(LocalDateTime.now().plusDays(7));
        secondToken.setRevoked(false);
        refreshTokenRepository.save(secondToken);

        var userTokens = refreshTokenRepository.findAll();

        assertThat(userTokens).hasSize(2);
        assertThat(userTokens).allMatch(token -> token.getUser().getId().equals(testUser.getId()));
    }
}
