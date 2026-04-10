package com.gaelectronica.vault.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Valida que las variables de entorno requeridas estén configuradas al iniciar la aplicación.
 * Esto previene que la app arranque con credenciales faltantes.
 */
@Configuration
public class EnvironmentValidator {

    private static final Logger logger = LoggerFactory.getLogger(EnvironmentValidator.class);

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${spring.mail.username:}")
    private String smtpUser;

    @Value("${spring.mail.password:}")
    private String smtpPassword;

    @Value("${app.email.sender:}")
    private String senderEmail;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    @PostConstruct
    public void validate() {
        logger.info("=== Validación de Variables de Entorno ===");
        logger.info("Perfil activo: {}", activeProfile);

        boolean hasErrors = false;

        // JWT Secret es obligatorio en producción, opcional en dev
        if (jwtSecret == null || jwtSecret.isBlank() || jwtSecret.startsWith("Default")) {
            if ("prod".equals(activeProfile)) {
                logger.error("❌ JWT_SECRET no está configurada o usa el valor por defecto");
                hasErrors = true;
            } else {
                logger.warn("⚠️  JWT_SECRET usa valor por defecto (solo para desarrollo)");
            }
        } else if (jwtSecret.length() < 32) {
            logger.error("❌ JWT_SECRET debe tener al menos 32 caracteres");
            hasErrors = true;
        } else {
            logger.info("✅ JWT_SECRET configurada correctamente");
        }

        // SMTP credentials
        if (smtpUser == null || smtpUser.isBlank() || smtpUser.contains("tu_usuario")) {
            if ("prod".equals(activeProfile)) {
                logger.error("❌ BREVO_SMTP_USER no está configurada");
                hasErrors = true;
            } else {
                logger.warn("⚠️  BREVO_SMTP_USER no configurada (email no funcionará)");
            }
        } else {
            logger.info("✅ BREVO_SMTP_USER configurada");
        }

        if (smtpPassword == null || smtpPassword.isBlank() || smtpPassword.contains("tu_api_key")) {
            if ("prod".equals(activeProfile)) {
                logger.error("❌ BREVO_SMTP_PASSWORD no está configurada");
                hasErrors = true;
            } else {
                logger.warn("⚠️  BREVO_SMTP_PASSWORD no configurada (email no funcionará)");
            }
        } else {
            logger.info("✅ BREVO_SMTP_PASSWORD configurada");
        }

        if (senderEmail == null || senderEmail.isBlank() || senderEmail.contains("tu_email")) {
            logger.warn("⚠️  BREVO_SENDER_EMAIL no configurada");
        } else {
            logger.info("✅ BREVO_SENDER_EMAIL configurada");
        }

        if (hasErrors) {
            logger.error("=== Validación FALLIDA - La aplicación no puede iniciar ===");
            logger.error("Configura las variables de entorno requeridas o revisa tu archivo .env");
            throw new IllegalStateException("Variables de entorno requeridas no configuradas para perfil: " + activeProfile);
        }

        logger.info("=== Validación exitosa - Iniciando aplicación ===");
    }
}
