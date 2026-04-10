package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.dto.LoginRequest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for security configuration.
 * Tests that endpoints are properly protected and authentication works correctly.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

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
    private String accessToken;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        doNothing().when(emailService).sendVerificationCode(anyString(), anyString());

        testUser = new User("Test User", "test@test.com", passwordEncoder.encode("password123"));
        testUser.setEmailVerified(true);
        userRepository.save(testUser);

        Account acc = new Account("123456789012", testUser);
        acc.setBalance(new BigDecimal("1000.00"));
        acc.setStatus("ACTIVE");
        testUser.setAccount(acc);
        userRepository.save(testUser);

        accessToken = jwtTokenProvider.generateToken(testUser);
    }

    // ===== PUBLIC ENDPOINTS (no auth required) =====

    @Test
    void publicEndpoints_register_shouldBeAccessible() throws Exception {
        String json = """
                {
                    "fullName": "New User",
                    "email": "new@test.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated());
    }

    @Test
    void publicEndpoints_login_shouldBeAccessible() throws Exception {
        String json = """
                {
                    "email": "test@test.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    @Test
    void publicEndpoints_h2Console_shouldBeAccessible() throws Exception {
        mockMvc.perform(get("/h2-console"))
                .andExpect(status().isOk());
    }

    @Test
    void publicEndpoints_imagenes_shouldBeAccessible() throws Exception {
        mockMvc.perform(get("/api/v1/imagenes"))
                .andExpect(status().isOk());
    }

    // ===== PROTECTED ENDPOINTS (auth required) =====

    @Test
    void protectedEndpoints_me_shouldRequireAuth() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpoints_createTransaction_shouldRequireAuth() throws Exception {
        String json = """
                {
                    "type": "CREDIT",
                    "amount": 100.00,
                    "description": "Test"
                }
                """;

        mockMvc.perform(post("/api/v1/accounts/1/transactions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpoints_listTransactions_shouldRequireAuth() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/1/transactions"))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpoints_transfer_shouldRequireAuth() throws Exception {
        String json = """
                {
                    "destinationAccountNumber": "123456789012",
                    "amount": 100.00,
                    "description": "Test"
                }
                """;

        mockMvc.perform(post("/api/v1/accounts/1/transfer")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isForbidden());
    }

    @Test
    void protectedEndpoints_accountSummary_shouldRequireAuth() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/1/summary"))
                .andExpect(status().isForbidden());
    }

    // ===== JWT AUTHENTICATION =====

    @Test
    void jwtAuthentication_shouldAcceptValidBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk());
    }

    @Test
    void jwtAuthentication_shouldRejectInvalidToken() throws Exception {
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer invalid.token.here"))
                .andExpect(status().isForbidden());
    }

    @Test
    void jwtAuthentication_shouldRejectMalformedToken() throws Exception {
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer not-a-jwt-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void jwtAuthentication_shouldRejectMissingBearerPrefix() throws Exception {
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", accessToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void jwtAuthentication_shouldAcceptAuthorizationHeaderOnly() throws Exception {
        mockMvc.perform(get("/api/v1/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("test@test.com"));
    }

    // ===== CSRF DISABLED (stateless API) =====

    @Test
    void csrf_disabled_postShouldWorkWithoutCsrfToken() throws Exception {
        String json = """
                {
                    "email": "test@test.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    // ===== METHOD NOT ALLOWED =====

    @Test
    void methodNotAllowed_getOnPostEndpoint_shouldReturn405() throws Exception {
        mockMvc.perform(get("/api/v1/login"))
                .andExpect(status().isMethodNotAllowed());
    }

    @Test
    void methodNotAllowed_deleteOnPostEndpoint_shouldReturn404Or405() throws Exception {
        mockMvc.perform(delete("/api/v1/login"))
                .andExpect(status().isNotFound());
    }
}
