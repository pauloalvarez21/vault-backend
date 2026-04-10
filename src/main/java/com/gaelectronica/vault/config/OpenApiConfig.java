package com.gaelectronica.vault.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configuración de OpenAPI/Swagger para documentación interactiva de la API.
 * 
 * Acceso:
 * - Swagger UI: http://localhost:8082/swagger-ui.html
 * - OpenAPI JSON: http://localhost:8082/api-docs
 */
@Configuration
public class OpenApiConfig {

    @Value("${app.openapi.server-url:http://localhost:8082}")
    private String serverUrl;

    @Bean
    public OpenAPI vaultOpenAPI() {
        // Definición del esquema de seguridad JWT Bearer
        String securitySchemeName = "Bearer Authentication";

        return new OpenAPI()
                .info(new Info()
                        .title("Vault Banking API")
                        .description("API RESTful de banca virtual con autenticación JWT, " +
                                "gestión de cuentas, transacciones y transferencias. " +
                                "Incluye verificación por email y recuperación de contraseña.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Gaelectronica")
                                .email("gaelectronica@gmail.com")
                                .url("https://github.com/gaelectronica"))
                        .license(new License()
                                .name("Proprietary")
                                .url("")))
                .servers(List.of(
                        new Server()
                                .url(serverUrl)
                                .description("Servidor de desarrollo"),
                        new Server()
                                .url("https://api.vault.com")
                                .description("Servidor de producción")
                ))
                .addSecurityItem(new SecurityRequirement()
                        .addList(securitySchemeName))
                .components(new Components()
                        .addSecuritySchemes(securitySchemeName,
                                new SecurityScheme()
                                        .name(securitySchemeName)
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")
                                        .description("Ingrese el token JWT obtenido del endpoint /api/v1/login")
                        )
                );
    }
}
