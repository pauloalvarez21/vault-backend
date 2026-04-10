package com.gaelectronica.vault.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaelectronica.vault.dto.UserRegistrationRequest;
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

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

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

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        doNothing().when(emailService).sendVerificationCode(anyString(), anyString());
    }

    @Test
    void register_shouldCreateUserAndReturn201() throws Exception {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("New User");
        request.setEmail("newuser@test.com");
        request.setPassword("password123");
        request.setDeviceId("device-123");
        request.setDeviceName("iPhone");
        request.setDeviceOs("iOS");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("New User"))
                .andExpect(jsonPath("$.email").value("newuser@test.com"))
                .andExpect(jsonPath("$.accountNumber").exists())
                .andExpect(jsonPath("$.balance").value(0.0));
    }

    @Test
    void register_shouldReturn400WhenEmailAlreadyExists() throws Exception {
        User existingUser = new User("Existing", "existing@test.com", passwordEncoder.encode("password"));
        userRepository.save(existingUser);

        Account acc = new Account("111222333444", existingUser);
        acc.setBalance(BigDecimal.ZERO);
        acc.setStatus("ACTIVE");
        existingUser.setAccount(acc);
        userRepository.save(existingUser);

        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Another User");
        request.setEmail("existing@test.com");
        request.setPassword("password123");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldReturn400WhenDeviceAlreadyRegistered() throws Exception {
        User existingUser = new User("Existing", "existing@test.com", passwordEncoder.encode("password"));
        existingUser.setDeviceId("device-unique");
        userRepository.save(existingUser);

        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("Another User");
        request.setEmail("another@test.com");
        request.setPassword("password123");
        request.setDeviceId("device-unique");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldReturn400WhenValidationFails() throws Exception {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("");
        request.setEmail("invalid-email");
        request.setPassword("12");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldAcceptNullDeviceId() throws Exception {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("No Device User");
        request.setEmail("nodevice@test.com");
        request.setPassword("password123");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fullName").value("No Device User"));
    }

    @Test
    void register_shouldReturn400WhenMissingRequiredFields() throws Exception {
        String jsonBody = "{}";

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void register_shouldReturn400WhenPasswordTooShort() throws Exception {
        UserRegistrationRequest request = new UserRegistrationRequest();
        request.setFullName("User");
        request.setEmail("user@test.com");
        request.setPassword("123");

        mockMvc.perform(post("/api/v1/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
