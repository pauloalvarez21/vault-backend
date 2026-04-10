package com.gaelectronica.vault.service;

import com.gaelectronica.vault.dto.LoginResponse;
import com.gaelectronica.vault.dto.TokenRefreshResponse;
import com.gaelectronica.vault.dto.UserProfileResponse;
import com.gaelectronica.vault.exception.EmailNotVerifiedException;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.RefreshToken;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import com.gaelectronica.vault.security.JwtTokenProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtTokenProvider jwtTokenProvider;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private AuthService authService;

    @Test
    void authenticate_shouldReturnTokensWhenCredentialsValid() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);
        user.setEmailVerified(true);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashedPassword")).thenReturn(true);
        when(jwtTokenProvider.generateToken(user)).thenReturn("access-token");

        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setToken("refresh-token");
        when(refreshTokenService.createRefreshToken(user)).thenReturn(refreshToken);

        LoginResponse result = authService.authenticate("test@test.com", "password123", "127.0.0.1", "Mozilla/5.0");

        assertThat(result.getAccessToken()).isEqualTo("access-token");
        assertThat(result.getRefreshToken()).isEqualTo("refresh-token");
    }

    @Test
    void authenticate_shouldThrowWhenUserNotFound() {
        when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.authenticate("unknown@test.com", "password123", "127.0.0.1", "Mozilla"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void authenticate_shouldThrowWhenPasswordIncorrect() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setEmailVerified(true);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrongPassword", "hashedPassword")).thenReturn(false);

        assertThatThrownBy(() -> authService.authenticate("test@test.com", "wrongPassword", "127.0.0.1", "Mozilla"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Credenciales inválidas");
    }

    @Test
    void authenticate_shouldThrowWhenEmailNotVerified() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setEmailVerified(false);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "hashedPassword")).thenReturn(true);

        assertThatThrownBy(() -> authService.authenticate("test@test.com", "password123", "127.0.0.1", "Mozilla"))
                .isInstanceOf(EmailNotVerifiedException.class)
                .hasMessage("Email no verificado. Por favor verifica tu cuenta primero.");
    }

    @Test
    void refreshToken_shouldReturnNewTokens() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);

        RefreshToken oldToken = new RefreshToken();
        oldToken.setToken("old-refresh");
        oldToken.setUser(user);
        oldToken.setExpiryDate(LocalDateTime.now().plusHours(1));
        oldToken.setRevoked(false);

        RefreshToken newToken = new RefreshToken();
        newToken.setToken("new-refresh");
        newToken.setUser(user);

        when(refreshTokenService.findByToken("old-refresh")).thenReturn(oldToken);
        when(refreshTokenService.verifyExpiration(oldToken)).thenReturn(oldToken);
        when(jwtTokenProvider.generateToken(user)).thenReturn("new-access");
        when(refreshTokenService.createRefreshToken(user)).thenReturn(newToken);

        TokenRefreshResponse result = authService.refreshToken("old-refresh", "127.0.0.1", "Mozilla");

        assertThat(result.getAccessToken()).isEqualTo("new-access");
        assertThat(result.getRefreshToken()).isEqualTo("new-refresh");
        assertThat(oldToken.isRevoked()).isTrue();
        verify(refreshTokenService).revokeToken(oldToken);
    }

    @Test
    void revokeRefreshToken_shouldCallService() {
        RefreshToken token = new RefreshToken();
        token.setToken("token-to-revoke");

        when(refreshTokenService.findByToken("token-to-revoke")).thenReturn(token);

        authService.revokeRefreshToken("token-to-revoke");

        verify(refreshTokenService).revokeToken(token);
    }

    @Test
    void getUserProfile_shouldReturnCompleteProfile() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setId(1L);

        Account account = new Account("123456789012", user);
        account.setId(1L);
        account.setBalance(new BigDecimal("1000.50"));
        account.setStatus("ACTIVE");
        user.setAccount(account);

        UserProfileResponse result = authService.getUserProfile(user);

        assertThat(result.getFullName()).isEqualTo("Test User");
        assertThat(result.getEmail()).isEqualTo("test@test.com");
        assertThat(result.getAccount().getAccountNumber()).isEqualTo("123456789012");
        assertThat(result.getAccount().getBalance()).isEqualByComparingTo(new BigDecimal("1000.50"));
        assertThat(result.getAccount().getStatus()).isEqualTo("ACTIVE");
    }
}
