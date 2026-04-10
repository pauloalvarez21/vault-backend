package com.gaelectronica.vault.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaelectronica.vault.dto.EmailVerificationRequest;
import com.gaelectronica.vault.dto.ForgotPasswordRequest;
import com.gaelectronica.vault.dto.ResendCodeRequest;
import com.gaelectronica.vault.dto.ResetPasswordRequest;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import com.gaelectronica.vault.service.EmailService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.bean.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class EmailVerificationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private EmailService emailService;

    @MockBean
    private AuditLogService auditLogService;

    private User unverifiedUser;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        doNothing().when(emailService).sendVerificationCode(anyString(), anyString());
        doNothing().when(emailService).sendPasswordResetCode(anyString(), anyString());

        // Create unverified user with a verification code
        unverifiedUser = new User("Unverified User", "unverified@test.com", passwordEncoder.encode("password123"));
        unverifiedUser.setEmailVerified(false);
        unverifiedUser.setVerificationCode("123456");
        unverifiedUser.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(10));
        userRepository.save(unverifiedUser);

        Account acc = new Account("111222333444", unverifiedUser);
        acc.setBalance(BigDecimal.ZERO);
        acc.setStatus("ACTIVE");
        unverifiedUser.setAccount(acc);
        userRepository.save(unverifiedUser);
    }

    @Test
    void verifyEmail_shouldReturnSuccessWhenCodeIsValid() throws Exception {
        EmailVerificationRequest request = new EmailVerificationRequest();
        request.setEmail("unverified@test.com");
        request.setVerificationCode("123456");

        mockMvc.perform(post("/api/v1/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Email verificado correctamente"));
    }

    @Test
    void verifyEmail_shouldReturn400WhenCodeIsIncorrect() throws Exception {
        EmailVerificationRequest request = new EmailVerificationRequest();
        request.setEmail("unverified@test.com");
        request.setVerificationCode("999999");

        mockMvc.perform(post("/api/v1/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Código incorrecto"));
    }

    @Test
    void verifyEmail_shouldReturn400WhenCodeIsExpired() throws Exception {
        unverifiedUser.setVerificationExpiresAt(LocalDateTime.now().minusMinutes(1));
        userRepository.save(unverifiedUser);

        EmailVerificationRequest request = new EmailVerificationRequest();
        request.setEmail("unverified@test.com");
        request.setVerificationCode("123456");

        mockMvc.perform(post("/api/v1/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Código expirado"));
    }

    @Test
    void verifyEmail_shouldReturn400WhenUserNotFound() throws Exception {
        EmailVerificationRequest request = new EmailVerificationRequest();
        request.setEmail("nonexistent@test.com");
        request.setVerificationCode("123456");

        mockMvc.perform(post("/api/v1/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resendCode_shouldReturnSuccessWhenValid() throws Exception {
        ResendCodeRequest request = new ResendCodeRequest();
        request.setEmail("unverified@test.com");

        mockMvc.perform(post("/api/v1/resend-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Código reenviado"));
    }

    @Test
    void resendCode_shouldReturn400WhenUserNotFound() throws Exception {
        ResendCodeRequest request = new ResendCodeRequest();
        request.setEmail("nonexistent@test.com");

        mockMvc.perform(post("/api/v1/resend-code")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void forgotPassword_shouldReturnSuccessWhenUserExists() throws Exception {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("unverified@test.com");

        mockMvc.perform(post("/api/v1/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Código enviado para restablecer contraseña"));
    }

    @Test
    void forgotPassword_shouldReturn400WhenUserNotFound() throws Exception {
        ForgotPasswordRequest request = new ForgotPasswordRequest();
        request.setEmail("nonexistent@test.com");

        mockMvc.perform(post("/api/v1/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void resetPassword_shouldReturnSuccessWhenCodeIsValid() throws Exception {
        // Set password reset code
        unverifiedUser.setPasswordResetCode("654321");
        unverifiedUser.setPasswordResetExpiresAt(LocalDateTime.now().plusMinutes(10));
        userRepository.save(unverifiedUser);

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("unverified@test.com");
        request.setVerificationCode("654321");
        request.setNewPassword("newPassword456");

        mockMvc.perform(post("/api/v1/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Contraseña actualizada"));
    }

    @Test
    void resetPassword_shouldReturn400WhenCodeIsIncorrect() throws Exception {
        unverifiedUser.setPasswordResetCode("654321");
        unverifiedUser.setPasswordResetExpiresAt(LocalDateTime.now().plusMinutes(10));
        userRepository.save(unverifiedUser);

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("unverified@test.com");
        request.setVerificationCode("000000");
        request.setNewPassword("newPassword456");

        mockMvc.perform(post("/api/v1/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Código incorrecto"));
    }

    @Test
    void resetPassword_shouldReturn400WhenCodeIsExpired() throws Exception {
        unverifiedUser.setPasswordResetCode("654321");
        unverifiedUser.setPasswordResetExpiresAt(LocalDateTime.now().minusMinutes(1));
        userRepository.save(unverifiedUser);

        ResetPasswordRequest request = new ResetPasswordRequest();
        request.setEmail("unverified@test.com");
        request.setVerificationCode("654321");
        request.setNewPassword("newPassword456");

        mockMvc.perform(post("/api/v1/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Código expirado"));
    }

    @Test
    void verifyEmail_shouldReturn400WhenValidationFails() throws Exception {
        EmailVerificationRequest request = new EmailVerificationRequest();
        request.setEmail("invalid-email");
        request.setVerificationCode("");

        mockMvc.perform(post("/api/v1/verify-email")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
