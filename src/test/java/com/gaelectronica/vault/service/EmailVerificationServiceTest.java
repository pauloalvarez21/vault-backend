package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailService emailService;

    private EmailVerificationService emailVerificationService;

    @BeforeEach
    void setUp() {
        emailVerificationService = new EmailVerificationService(userRepository, emailService);
        // Set code expiration via reflection
        try {
            var field = EmailVerificationService.class.getDeclaredField("codeExpirationMinutes");
            field.setAccessible(true);
            field.set(emailVerificationService, 10);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void generateVerificationCode_shouldReturnSixDigitCode() {
        String code = emailVerificationService.generateVerificationCode();

        assertThat(code).hasSize(6);
        assertThat(code).matches("[0-9]{6}");
    }

    @Test
    void sendVerificationCode_shouldSendEmailWhenUserExistsAndNotVerified() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setEmailVerified(false);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        emailVerificationService.sendVerificationCode("test@test.com");

        verify(emailService, times(1)).sendVerificationCode(eq("test@test.com"), anyString());
        verify(userRepository, times(1)).save(argThat(savedUser ->
                savedUser.getVerificationCode() != null &&
                savedUser.getVerificationExpiresAt() != null
        ));
    }

    @Test
    void sendVerificationCode_shouldThrowWhenUserNotFound() {
        when(userRepository.findByEmail("unknown@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> emailVerificationService.sendVerificationCode("unknown@test.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuario no encontrado");
    }

    @Test
    void sendVerificationCode_shouldThrowWhenEmailAlreadyVerified() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setEmailVerified(true);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> emailVerificationService.sendVerificationCode("test@test.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El email ya está verificado");
    }

    @Test
    void sendPasswordResetCode_shouldSendEmailWhenUserExists() {
        User user = new User("Test User", "test@test.com", "hashedPassword");

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        emailVerificationService.sendPasswordResetCode("test@test.com");

        verify(emailService, times(1)).sendPasswordResetCode(eq("test@test.com"), anyString());
        verify(userRepository, times(1)).save(argThat(savedUser ->
                savedUser.getPasswordResetCode() != null &&
                savedUser.getPasswordResetExpiresAt() != null
        ));
    }

    @Test
    void verifyEmail_shouldReturnTrueWhenCodeIsValid() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setVerificationCode("123456");
        user.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(5));
        user.setEmailVerified(false);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        boolean result = emailVerificationService.verifyEmail("test@test.com", "123456");

        assertThat(result).isTrue();
        assertThat(user.isEmailVerified()).isTrue();
        assertThat(user.getVerificationCode()).isNull();
        assertThat(user.getVerificationExpiresAt()).isNull();
    }

    @Test
    void verifyEmail_shouldThrowWhenUserNotFound() {
        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> emailVerificationService.verifyEmail("test@test.com", "123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Usuario no encontrado");
    }

    @Test
    void verifyEmail_shouldThrowWhenNoCodeGenerated() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setVerificationCode(null);

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> emailVerificationService.verifyEmail("test@test.com", "123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("No hay código de verificación generado");
    }

    @Test
    void verifyEmail_shouldThrowWhenCodeExpired() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setVerificationCode("123456");
        user.setVerificationExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> emailVerificationService.verifyEmail("test@test.com", "123456"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Código expirado");
    }

    @Test
    void verifyEmail_shouldThrowWhenCodeIncorrect() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setVerificationCode("123456");
        user.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(5));

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> emailVerificationService.verifyEmail("test@test.com", "999999"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Código incorrecto");
    }

    @Test
    void resetPassword_shouldReturnTrueWhenCodeIsValid() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setPasswordResetCode("654321");
        user.setPasswordResetExpiresAt(LocalDateTime.now().plusMinutes(5));

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));
        when(userRepository.save(any(User.class))).thenReturn(user);

        boolean result = emailVerificationService.resetPassword("test@test.com", "654321", "newPassword123");

        assertThat(result).isTrue();
        assertThat(user.getPasswordResetCode()).isNull();
        assertThat(user.getPasswordResetExpiresAt()).isNull();
    }

    @Test
    void resetPassword_shouldThrowWhenCodeExpired() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setPasswordResetCode("654321");
        user.setPasswordResetExpiresAt(LocalDateTime.now().minusMinutes(1));

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> emailVerificationService.resetPassword("test@test.com", "654321", "newPassword123"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Código expirado");
    }

    @Test
    void checkResendLimit_shouldThrowWhenTooManyAttempts() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(30));

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> emailVerificationService.checkResendLimit("test@test.com"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Demasiados intentos. Espere un momento.");
    }

    @Test
    void checkResendLimit_shouldNotThrowWhenLimitNotReached() {
        User user = new User("Test User", "test@test.com", "hashedPassword");
        user.setVerificationExpiresAt(LocalDateTime.now().minusHours(2));

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(user));

        // Should not throw exception
        emailVerificationService.checkResendLimit("test@test.com");
    }
}
