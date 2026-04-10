package com.gaelectronica.vault.service;

import com.gaelectronica.vault.dto.UserRegistrationRequest;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private AccountService accountService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private EmailVerificationService emailVerificationService;

    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private UserService userService;

    @Test
    void register_shouldCreateUserAndAccountSuccessfully() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Test User");
        request.setEmail("test@test.com");
        request.setPassword("password123");
        request.setDeviceId("device-123");
        request.setDeviceName("iPhone");
        request.setDeviceOs("iOS");

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.empty());
        when(userRepository.findByDeviceId("device-123")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashedPassword");

        User savedUser = new User("Test User", "test@test.com", "hashedPassword");
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Account account = new Account("123456789012", savedUser);
        account.setId(1L);
        when(accountService.createAccountForUser(savedUser)).thenReturn(account);

        Account result = userService.register(request);

        assertThat(result).isEqualTo(account);
        verify(userRepository).save(argThat(user ->
                user.getFullName().equals("Test User") &&
                user.getEmail().equals("test@test.com") &&
                user.getPasswordHash().equals("hashedPassword") &&
                user.getDeviceId().equals("device-123")
        ));
        verify(accountService).createAccountForUser(any(User.class));
        verify(emailVerificationService).sendVerificationCode("test@test.com");
    }

    @Test
    void register_shouldThrowWhenEmailAlreadyExists() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setEmail("test@test.com");

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El correo ya está registrado");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_shouldThrowWhenDeviceAlreadyRegistered() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setEmail("test@test.com");
        request.setDeviceId("device-123");

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.empty());
        when(userRepository.findByDeviceId("device-123")).thenReturn(Optional.of(new User()));

        assertThatThrownBy(() -> userService.register(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("El dispositivo ya está registrado");

        verify(userRepository, never()).save(any());
    }

    @Test
    void register_shouldAllowNullDeviceId() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Test User");
        request.setEmail("test@test.com");
        request.setPassword("password123");

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashedPassword");

        User savedUser = new User("Test User", "test@test.com", "hashedPassword");
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Account account = new Account("123456789012", savedUser);
        when(accountService.createAccountForUser(savedUser)).thenReturn(account);

        Account result = userService.register(request);

        assertThat(result).isNotNull();
        verify(userRepository, never()).findByDeviceId(any());
    }

    @Test
    void register_shouldAllowBlankDeviceId() {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Test User");
        request.setEmail("test@test.com");
        request.setPassword("password123");
        request.setDeviceId("   ");

        when(userRepository.findByEmail("test@test.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashedPassword");

        User savedUser = new User("Test User", "test@test.com", "hashedPassword");
        savedUser.setId(1L);
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Account account = new Account("123456789012", savedUser);
        when(accountService.createAccountForUser(savedUser)).thenReturn(account);

        Account result = userService.register(request);

        assertThat(result).isNotNull();
        verify(userRepository, never()).findByDeviceId(any());
    }
}
