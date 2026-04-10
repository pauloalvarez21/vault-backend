package com.gaelectronica.vault.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.email.sender:noreply@vault.com}")
    private String senderEmail;

    public EmailService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public void sendVerificationCode(String toEmail, String verificationCode) {
        String subject = "Tu código de verificación Vault";
        String message = String.format(
                "Tu código de verificación Vault es: %s. Expira en 10 minutos.",
                verificationCode
        );

        sendEmail(toEmail, subject, message);
    }

    public void sendPasswordResetCode(String toEmail, String resetCode) {
        String subject = "Restablecer contraseña - Vault";
        String message = String.format(
                "Tu código para restablecer la contraseña Vault es: %s. Expira en 10 minutos.",
                resetCode
        );

        sendEmail(toEmail, subject, message);
    }

    private void sendEmail(String toEmail, String subject, String message) {
        try {
            SimpleMailMessage mailMessage = new SimpleMailMessage();
            mailMessage.setFrom(senderEmail);
            mailMessage.setTo(toEmail);
            mailMessage.setSubject(subject);
            mailMessage.setText(message);

            mailSender.send(mailMessage);
            logger.info("Email enviado a: {}", toEmail);
        } catch (Exception e) {
            logger.error("Error al enviar email a: {}. Error: {}", toEmail, e.getMessage());
            // In development, we log the code instead of failing
            logger.warn("CÓDIGO DE VERIFICACIÓN (DEV): {}", message);
        }
    }
}
