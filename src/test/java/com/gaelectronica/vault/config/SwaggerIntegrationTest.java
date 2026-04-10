package com.gaelectronica.vault.config;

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

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Integration tests for Swagger/OpenAPI documentation.
 * Verifies that the API docs are accessible and properly structured.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SwaggerIntegrationTest {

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

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        doNothing().when(emailService).sendVerificationCode(anyString(), anyString());

        User user = new User("Test User", "test@test.com", passwordEncoder.encode("password123"));
        user.setEmailVerified(true);
        userRepository.save(user);

        Account acc = new Account("123456789012", user);
        acc.setBalance(new BigDecimal("1000.00"));
        acc.setStatus("ACTIVE");
        user.setAccount(acc);
        userRepository.save(user);
    }

    @Test
    void swaggerUi_shouldBeAccessible() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
    }

    @Test
    void swaggerUi_shouldRedirectToIndex() throws Exception {
        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk());
    }

    @Test
    void apiDocs_shouldReturnOpenApiJson() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty())
                .andExpect(jsonPath("$.info.title").value("Vault Banking API"))
                .andExpect(jsonPath("$.info.version").value("1.0.0"))
                .andExpect(jsonPath("$.info.contact.name").value("Gaelectronica"))
                .andExpect(jsonPath("$.servers", hasSize(2)));
    }

    @Test
    void openApiJson_shouldContainAllTags() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.tags", hasSize(4)))
                .andExpect(jsonPath("$.tags[*].name", hasItems(
                        "Autenticación",
                        "Usuarios",
                        "Verificación de Email",
                        "Cuentas y Transacciones"
                )));
    }

    @Test
    void openApiJson_shouldContainSecurityScheme() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.components.securitySchemes").exists())
                .andExpect(jsonPath("$.components.securitySchemes['Bearer Authentication'].type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes['Bearer Authentication'].scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes['Bearer Authentication'].bearerFormat").value("JWT"));
    }

    @Test
    void openApiJson_shouldContainLoginEndpoint() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/login'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.summary").value("Iniciar sesión"))
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.responses.200").exists())
                .andExpect(jsonPath("$.paths['/api/v1/login'].post.responses.429").exists());
    }

    @Test
    void openApiJson_shouldContainRegisterEndpoint() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/register'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/register'].post.summary").value("Registrar nuevo usuario"))
                .andExpect(jsonPath("$.paths['/api/v1/register'].post.responses.201").exists());
    }

    @Test
    void openApiJson_shouldContainMeEndpoint() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/me'].get").exists())
                .andExpect(jsonPath("$.paths['/api/v1/me'].get.summary").value("Obtener perfil del usuario"))
                .andExpect(jsonPath("$.paths['/api/v1/me'].get.security", hasSize(1)));
    }

    @Test
    void openApiJson_shouldContainTransferEndpoint() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.paths['/api/v1/accounts/{accountId}/transfer'].post").exists())
                .andExpect(jsonPath("$.paths['/api/v1/accounts/{accountId}/transfer'].post.summary").value("Transferir fondos"));
    }

    @Test
    void openApiJson_shouldContainAllComponents() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath("$.components.schemas").exists())
                .andExpect(jsonPath("$.components.schemas.LoginRequest").exists())
                .andExpect(jsonPath("$.components.schemas.LoginResponse").exists())
                .andExpect(jsonPath("$.components.schemas.UserRegistrationRequest").exists())
                .andExpect(jsonPath("$.components.schemas.TransactionResponse").exists())
                .andExpect(jsonPath("$.components.schemas.TransferRequest").exists());
    }
}
