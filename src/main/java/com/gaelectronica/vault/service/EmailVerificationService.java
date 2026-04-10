package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
public class EmailVerificationService {

    private final UserRepository userRepository;
    private final EmailService emailService;

    @Value("${app.email.verification-code-expiration-minutes:10}")
    private int codeExpirationMinutes;

    @Value("${app.email.max-resend-per-hour:3}")
    private int maxResendPerHour;

    public EmailVerificationService(UserRepository userRepository, EmailService emailService) {
        this.userRepository = userRepository;
        this.emailService = emailService;
    }

    public String generateVerificationCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000); // 6-digit code
        return String.valueOf(code);
    }

    @Transactional
    public void sendVerificationCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (user.isEmailVerified()) {
            throw new IllegalArgumentException("El email ya está verificado");
        }

        String code = generateVerificationCode();
        user.setVerificationCode(code);
        user.setVerificationExpiresAt(LocalDateTime.now().plusMinutes(codeExpirationMinutes));
        userRepository.save(user);

        emailService.sendVerificationCode(email, code);
    }

    @Transactional
    public void sendPasswordResetCode(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        String code = generateVerificationCode();
        user.setPasswordResetCode(code);
        user.setPasswordResetExpiresAt(LocalDateTime.now().plusMinutes(codeExpirationMinutes));
        userRepository.save(user);

        emailService.sendPasswordResetCode(email, code);
    }

    @Transactional
    public boolean verifyEmail(String email, String verificationCode) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (user.getVerificationCode() == null) {
            throw new IllegalArgumentException("No hay código de verificación generado");
        }

        if (LocalDateTime.now().isAfter(user.getVerificationExpiresAt())) {
            throw new IllegalArgumentException("Código expirado");
        }

        if (!user.getVerificationCode().equals(verificationCode)) {
            throw new IllegalArgumentException("Código incorrecto");
        }

        user.setEmailVerified(true);
        user.setVerificationCode(null);
        user.setVerificationExpiresAt(null);
        userRepository.save(user);

        return true;
    }

    @Transactional
    public boolean resetPassword(String email, String verificationCode, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (user.getPasswordResetCode() == null) {
            throw new IllegalArgumentException("No hay código de restablecimiento generado");
        }

        if (LocalDateTime.now().isAfter(user.getPasswordResetExpiresAt())) {
            throw new IllegalArgumentException("Código expirado");
        }

        if (!user.getPasswordResetCode().equals(verificationCode)) {
            throw new IllegalArgumentException("Código incorrecto");
        }

        user.setPasswordResetCode(null);
        user.setPasswordResetExpiresAt(null);
        userRepository.save(user);

        return true;
    }

    public void checkResendLimit(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (user.getVerificationExpiresAt() != null) {
            LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);
            if (user.getVerificationExpiresAt().isAfter(oneHourAgo)) {
                throw new IllegalArgumentException("Demasiados intentos. Espere un momento.");
            }
        }
    }
}
