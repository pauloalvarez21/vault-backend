package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.service.EmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/test")
public class TestController {

    private final EmailService emailService;

    public TestController(EmailService emailService) {
        this.emailService = emailService;
    }

    @PostMapping("/send-email")
    public ResponseEntity<String> sendTestEmail() {
        emailService.sendVerificationCode("gaelectronica@gmail.com", "123456");
        return ResponseEntity.ok("Email de prueba enviado a gaelectronica@gmail.com");
    }
}
