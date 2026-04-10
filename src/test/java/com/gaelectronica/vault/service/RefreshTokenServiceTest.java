package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.RefreshToken;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.RefreshTokenRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    private RefreshTokenService refreshTokenService;

    @BeforeEach
    void setUp() {
        refreshTokenService = new RefreshTokenService(refreshTokenRepository, 604800000L); // 7 days
    }

    @Test
    void createRefreshToken_shouldSaveAndReturnToken() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);

        when(refreshTokenRepository.save(any(RefreshToken.class))).thenAnswer(invocation -> {
            RefreshToken token = invocation.getArgument(0);
            token.setId(1L);
            return token;
        });

        RefreshToken result = refreshTokenService.createRefreshToken(user);

        assertThat(result).isNotNull();
        assertThat(result.getToken()).isNotNull();
        assertThat(result.getUser()).isEqualTo(user);
        assertThat(result.isRevoked()).isFalse();
        assertThat(result.getExpiryDate()).isAfter(LocalDateTime.now());

        verify(refreshTokenRepository, times(1)).save(any(RefreshToken.class));
    }

    @Test
    void findByToken_shouldReturnTokenWhenExists() {
        String tokenValue = UUID.randomUUID().toString();
        User user = new User("Test User", "test@test.com", "hashedPassword");
        RefreshToken expectedToken = new RefreshToken();
        expectedToken.setToken(tokenValue);
        expectedToken.setUser(user);

        when(refreshTokenRepository.findByToken(tokenValue)).thenReturn(Optional.of(expectedToken));

        RefreshToken result = refreshTokenService.findByToken(tokenValue);

        assertThat(result).isEqualTo(expectedToken);
    }

    @Test
    void findByToken_shouldThrowWhenNotFound() {
        String tokenValue = "invalid-token";
        when(refreshTokenRepository.findByToken(tokenValue)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> refreshTokenService.findByToken(tokenValue))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh token inválido");
    }

    @Test
    void verifyExpiration_shouldReturnTokenWhenValid() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        RefreshToken token = new RefreshToken();
        token.setToken("valid-token");
        token.setUser(user);
        token.setExpiryDate(LocalDateTime.now().plusDays(1));
        token.setRevoked(false);

        RefreshToken result = refreshTokenService.verifyExpiration(token);

        assertThat(result).isEqualTo(token);
    }

    @Test
    void verifyExpiration_shouldThrowAndRevokeWhenExpired() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        RefreshToken token = new RefreshToken();
        token.setToken("expired-token");
        token.setUser(user);
        token.setExpiryDate(LocalDateTime.now().minusDays(1));
        token.setRevoked(false);

        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(token);

        assertThatThrownBy(() -> refreshTokenService.verifyExpiration(token))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh token expirado o revocado");

        assertThat(token.isRevoked()).isTrue();
        verify(refreshTokenRepository, times(1)).save(token);
    }

    @Test
    void verifyExpiration_shouldThrowAndRevokeWhenAlreadyRevoked() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        RefreshToken token = new RefreshToken();
        token.setToken("revoked-token");
        token.setUser(user);
        token.setExpiryDate(LocalDateTime.now().plusDays(1));
        token.setRevoked(true);

        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(token);

        assertThatThrownBy(() -> refreshTokenService.verifyExpiration(token))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Refresh token expirado o revocado");

        verify(refreshTokenRepository, times(1)).save(token);
    }

    @Test
    void revokeToken_shouldSetRevokedTrue() {
        RefreshToken token = new RefreshToken();
        token.setToken("token-to-revoke");
        token.setRevoked(false);

        when(refreshTokenRepository.save(any(RefreshToken.class))).thenReturn(token);

        refreshTokenService.revokeToken(token);

        assertThat(token.isRevoked()).isTrue();
        verify(refreshTokenRepository, times(1)).save(token);
    }

    @Test
    void deleteByToken_shouldCallRepository() {
        String tokenValue = "delete-this-token";

        refreshTokenService.deleteByToken(tokenValue);

        verify(refreshTokenRepository, times(1)).deleteByToken(tokenValue);
    }
}
