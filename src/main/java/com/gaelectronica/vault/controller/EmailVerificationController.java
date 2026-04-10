package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.dto.EmailVerificationRequest;
import com.gaelectronica.vault.dto.EmailVerificationResponse;
import com.gaelectronica.vault.dto.ForgotPasswordRequest;
import com.gaelectronica.vault.dto.ResendCodeRequest;
import com.gaelectronica.vault.dto.ResetPasswordRequest;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import com.gaelectronica.vault.service.EmailVerificationService;
import com.gaelectronica.vault.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Tag(name = "Verificación de Email", description = "Verificación de cuenta, reenvío de códigos y recuperación de contraseña")
@RestController
@RequestMapping("/api/v1")
public class EmailVerificationController {

    private final EmailVerificationService emailVerificationService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public EmailVerificationController(EmailVerificationService emailVerificationService,
                                       UserRepository userRepository,
                                       PasswordEncoder passwordEncoder) {
        this.emailVerificationService = emailVerificationService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Operation(
            summary = "Verificar email",
            description = "Verifica la cuenta del usuario usando el código de 6 dígitos enviado por email."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Email verificado",
                    content = @Content(schema = @Schema(implementation = EmailVerificationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Código incorrecto, expirado o usuario no encontrado")
    })
    @PostMapping("/verify-email")
    public ResponseEntity<EmailVerificationResponse> verifyEmail(@Valid @RequestBody EmailVerificationRequest request) {
        try {
            boolean verified = emailVerificationService.verifyEmail(request.getEmail(), request.getVerificationCode());
            return ResponseEntity.ok(new EmailVerificationResponse(true, "Email verificado correctamente", true));
        } catch (IllegalArgumentException e) {
            String message = e.getMessage();
            if (message.equals("Código expirado")) {
                return ResponseEntity.badRequest().body(new EmailVerificationResponse(false, "Código expirado"));
            } else if (message.equals("Código incorrecto")) {
                return ResponseEntity.badRequest().body(new EmailVerificationResponse(false, "Código incorrecto"));
            }
            return ResponseEntity.badRequest().body(new EmailVerificationResponse(false, message));
        }
    }

    @Operation(
            summary = "Reenviar código de verificación",
            description = "Reenvía el código de verificación al email del usuario. " +
                    "Limitado a 3 reenvíos por hora."
    )
    @PostMapping("/resend-code")
    public ResponseEntity<Map<String, Object>> resendCode(@Valid @RequestBody ResendCodeRequest request) {
        try {
            emailVerificationService.checkResendLimit(request.getEmail());
            emailVerificationService.sendVerificationCode(request.getEmail());
            return ResponseEntity.ok(Map.of("success", true, "message", "Código reenviado"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @Operation(
            summary = "Olvidé mi contraseña",
            description = "Envía un código de restablecimiento de contraseña al email del usuario."
    )
    @PostMapping("/forgot-password")
    public ResponseEntity<Map<String, Object>> forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        try {
            emailVerificationService.sendPasswordResetCode(request.getEmail());
            return ResponseEntity.ok(Map.of("success", true, "message", "Código enviado para restablecer contraseña"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", e.getMessage()));
        }
    }

    @Operation(
            summary = "Restablecer contraseña",
            description = "Establece una nueva contraseña usando el código de restablecimiento enviado por email."
    )
    @PostMapping("/reset-password")
    public ResponseEntity<Map<String, Object>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        try {
            boolean reset = emailVerificationService.resetPassword(
                    request.getEmail(),
                    request.getVerificationCode(),
                    request.getNewPassword()
            );

            if (reset) {
                User user = userRepository.findByEmail(request.getEmail())
                        .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
                user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
                userRepository.save(user);

                return ResponseEntity.ok(Map.of("success", true, "message", "Contraseña actualizada"));
            }

            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Error al restablecer contraseña"));
        } catch (IllegalArgumentException e) {
            String message = e.getMessage();
            if (message.equals("Código expirado")) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Código expirado"));
            } else if (message.equals("Código incorrecto")) {
                return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Código incorrecto"));
            }
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", message));
        }
    }
}
