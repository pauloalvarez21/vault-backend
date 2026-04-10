package com.gaelectronica.vault.config;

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
 * Integration tests for CORS configuration.
 * Verifies that CORS headers are properly set for different origins.
 */
@SpringBootTest
@AutoConfigureMockMvc
class CorsIntegrationTest {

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
    }

    @Test
    void cors_shouldAllowOriginsFromConfig() throws Exception {
        mockMvc.perform(options("/api/v1/login")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().exists("Access-Control-Allow-Methods"))
                .andExpect(header().exists("Access-Control-Allow-Headers"));
    }

    @Test
    void cors_shouldAllowViteOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/login")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void cors_shouldAllowAngularOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/login")
                        .header("Origin", "http://localhost:4200")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:4200"));
    }

    @Test
    void cors_shouldRejectUnauthorizedOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/login")
                        .header("Origin", "http://malicious-site.com")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void cors_shouldAllowCredentials() throws Exception {
        mockMvc.perform(options("/api/v1/login")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void cors_shouldExposeAuthorizationHeader() throws Exception {
        mockMvc.perform(options("/api/v1/me")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Expose-Headers", org.hamcrest.core.StringContains.containsString("Authorization")));
    }

    @Test
    void cors_shouldWorkWithActualPostRequest() throws Exception {
        String json = """
                {
                    "email": "test@test.com",
                    "password": "password123"
                }
                """;

        mockMvc.perform(post("/api/v1/login")
                        .header("Origin", "http://localhost:3000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(header().string("Access-Control-Allow-Credentials", "true"));
    }

    @Test
    void cors_shouldWorkWithGetRequestWithAuthHeader() throws Exception {
        String token = jwtTokenProvider.generateToken(testUser);

        mockMvc.perform(get("/api/v1/me")
                        .header("Origin", "http://localhost:3000")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"))
                .andExpect(jsonPath("$.email").value("test@test.com"));
    }

    @Test
    void cors_preflight_shouldReturnMaxAge() throws Exception {
        mockMvc.perform(options("/api/v1/register")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Max-Age", "3600"));
    }

    @Test
    void cors_shouldAllowAllConfiguredMethods() throws Exception {
        String origin = "http://localhost:3000";

        // Test GET
        mockMvc.perform(options("/api/v1/accounts/1/summary")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(header().string("Access-Control-Allow-Origin", origin));

        // Test POST
        mockMvc.perform(options("/api/v1/register")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "POST"))
                .andExpect(header().string("Access-Control-Allow-Origin", origin));

        // Test PUT
        mockMvc.perform(options("/api/v1/accounts/1/transfer")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(header().string("Access-Control-Allow-Origin", origin));

        // Test DELETE
        mockMvc.perform(options("/api/v1/logout")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "DELETE"))
                .andExpect(header().string("Access-Control-Allow-Origin", origin));

        // Test PATCH
        mockMvc.perform(options("/api/v1/accounts/1/transactions")
                        .header("Origin", origin)
                        .header("Access-Control-Request-Method", "PATCH"))
                .andExpect(header().string("Access-Control-Allow-Origin", origin));
    }
}
