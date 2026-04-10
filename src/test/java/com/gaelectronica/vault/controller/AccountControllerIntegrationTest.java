package com.gaelectronica.vault.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaelectronica.vault.dto.LoginRequest;
import com.gaelectronica.vault.dto.LoginResponse;
import com.gaelectronica.vault.dto.TransactionRequest;
import com.gaelectronica.vault.dto.TransferRequest;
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

@SpringBootTest
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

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

        // Create verified test user with account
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
    void createTransaction_credit_shouldIncreaseBalance() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setType("CREDIT");
        request.setAmount(new BigDecimal("500.00"));
        request.setDescription("Deposit");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("CREDIT"))
                .andExpect(jsonPath("$.amount").value(500.00))
                .andExpect(jsonPath("$.balanceAfter").value(1500.00))
                .andExpect(jsonPath("$.description").value("Deposit"));
    }

    @Test
    void createTransaction_debit_shouldDecreaseBalance() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setType("DEBIT");
        request.setAmount(new BigDecimal("300.00"));
        request.setDescription("Withdrawal");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("DEBIT"))
                .andExpect(jsonPath("$.amount").value(300.00))
                .andExpect(jsonPath("$.balanceAfter").value(700.00));
    }

    @Test
    void createTransaction_shouldReturn400WhenInsufficientFunds() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setType("DEBIT");
        request.setAmount(new BigDecimal("2000.00"));
        request.setDescription("Too much");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createTransaction_shouldReturn403WhenNotAuthenticated() throws Exception {
        TransactionRequest request = new TransactionRequest();
        request.setType("CREDIT");
        request.setAmount(new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isForbidden());
    }

    @Test
    void createTransaction_shouldReturn400WhenValidationFails() throws Exception {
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
    void listTransactions_shouldReturnAllTransactions() throws Exception {
        // Create a transaction first
        TransactionRequest txRequest = new TransactionRequest();
        txRequest.setType("CREDIT");
        txRequest.setAmount(new BigDecimal("200.00"));
        txRequest.setDescription("Deposit");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(txRequest)))
                .andExpect(status().isOk());

        // List transactions
        mockMvc.perform(get("/api/v1/accounts/{accountId}/transactions", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void listTransactionsPaged_shouldReturnPaginatedResults() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{accountId}/transactions/paged", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void listTransactionsWithCounterparty_shouldReturnTransactionsWithCounterpartyInfo() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{accountId}/transactions/detailed", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    @Test
    void transfer_shouldSucceedWithSufficientFunds() throws Exception {
        // Create destination user
        User destUser = new User("Dest User", "dest@test.com", passwordEncoder.encode("password123"));
        destUser.setEmailVerified(true);
        userRepository.save(destUser);

        Account destAccount = new Account("999888777666", destUser);
        destAccount.setBalance(new BigDecimal("500.00"));
        destAccount.setStatus("ACTIVE");
        destUser.setAccount(destAccount);
        userRepository.save(destUser);

        TransferRequest request = new TransferRequest();
        request.setDestinationAccountNumber("999888777666");
        request.setAmount(new BigDecimal("100.00"));
        request.setDescription("Payment");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transfer", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(100.00))
                .andExpect(jsonPath("$.sourceAccountNumber").value("123456789012"))
                .andExpect(jsonPath("$.destinationAccountNumber").value("999888777666"));
    }

    @Test
    void transfer_shouldReturn400WhenInsufficientFunds() throws Exception {
        TransferRequest request = new TransferRequest();
        request.setDestinationAccountNumber("999888777666");
        request.setAmount(new BigDecimal("9999.00"));
        request.setDescription("Too much");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transfer", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_shouldReturn400WhenTransferringToSelf() throws Exception {
        TransferRequest request = new TransferRequest();
        request.setDestinationAccountNumber("123456789012");
        request.setAmount(new BigDecimal("100.00"));
        request.setDescription("Self transfer");

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transfer", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void transfer_shouldReturn400WhenDestinationNotFound() throws Exception {
        TransferRequest request = new TransferRequest();
        request.setDestinationAccountNumber("000000000000");
        request.setAmount(new BigDecimal("100.00"));

        mockMvc.perform(post("/api/v1/accounts/{accountId}/transfer", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getAccountSummary_shouldReturnAccountDetails() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{accountId}/summary", testAccount.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value("123456789012"))
                .andExpect(jsonPath("$.balance").value(1000.00))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getAccountSummary_shouldReturn403ForOtherUsersAccount() throws Exception {
        User otherUser = new User("Other", "other@test.com", passwordEncoder.encode("password"));
        otherUser.setEmailVerified(true);
        userRepository.save(otherUser);

        Account otherAccount = new Account("555666777888", otherUser);
        otherAccount.setBalance(new BigDecimal("100.00"));
        otherAccount.setStatus("ACTIVE");
        otherUser.setAccount(otherAccount);
        userRepository.save(otherUser);

        mockMvc.perform(get("/api/v1/accounts/{accountId}/summary", otherAccount.getId())
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAccountSummary_shouldReturn403WhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/v1/accounts/{accountId}/summary", testAccount.getId()))
                .andExpect(status().isForbidden());
    }
}
