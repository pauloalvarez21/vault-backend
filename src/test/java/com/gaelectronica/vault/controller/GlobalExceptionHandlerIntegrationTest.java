package com.gaelectronica.vault.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaelectronica.vault.dto.LoginRequest;
import com.gaelectronica.vault.dto.TransactionRequest;
import com.gaelectronica.vault.dto.UserRegistrationRequest;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import com.gaelectronica.vault.security.JwtTokenProvider;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class GlobalExceptionHandlerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockBean
    private EmailService emailService;

    @MockBean
    private AuditLogService auditLogService;

    private User testUser;
    private Account testAccount;
    private String accessToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        doNothing().when(emailService).sendVerificationCode(anyString(), anyString());

        testUser = new User("Test User", "test@test.com", passwordEncoder.encode("password123"));
        testUser.setEmailVerified(true);
        userRepository.save(testUser);

        testAccount = new Account("123456789012", testUser);
        testAccount.setBalance(new BigDecimal("1000.00"));
        testAccount.setStatus("ACTIVE");
        testUser.setAccount(testAccount);
        userRepository.save(testUser);

        accessToken = jwtTokenProvider.generateToken(testUser);
    }

    @Test
    void handleValidation_shouldReturn400WithFieldErrors() throws Exception {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("");
        request.setEmail("invalid-email");
        request.setPassword("12");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.email").exists())
                .andExpect(jsonPath("$.password").exists());
    }

    @Test
    void handleIllegalArgument_shouldReturn400WithErrorMessage() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("nonexistent@test.com");
        request.setPassword("password123");

        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void handleAuthentication_shouldReturn403WhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    void handleAuthentication_shouldReturn403WithInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void handleUnauthorizedTransaction_shouldReturn403() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setType("CREDIT");
        request.setAmount(new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void handleEmailNotVerified_shouldReturn403() throws Exception {
        User unverifiedUser = new User("Unverified", "unverified@test.com", passwordEncoder.encode("password"));
        userRepository.save(unverifiedUser);

        LoginRequest request = new LoginRequest();
        request.setEmail("unverified@test.com");
        request.setPassword("password");

        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void handleTransactionValidation_shouldReturn400() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setType("CREDIT");
        request.setAmount(new BigDecimal("0"));

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void handleLoginValidation_shouldReturn400() throws Exception {
        LoginRequest request = new LoginRequest();
        request.setEmail("");
        request.setPassword("");

        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void handleNotFoundAccount_shouldReturn403() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/999999/summary")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());
    }
}
