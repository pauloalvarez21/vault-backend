package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private EmailService emailService;

    @BeforeEach
    void setUp() {
        emailService = new EmailService(mailSender);
        // Use reflection to set senderEmail field
        try {
            var field = EmailService.class.getDeclaredField("senderEmail");
            field.setAccessible(true);
            field.set(emailService, "test@vault.com");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void sendVerificationCode_shouldSendEmailSuccessfully() {
        String email = "user@test.com";
        String code = "123456";

        doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> emailService.sendVerificationCode(email, code))
                .doesNotThrowAnyException();

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendPasswordResetCode_shouldSendEmailSuccessfully() {
        String email = "user@test.com";
        String code = "654321";

        doNothing().when(mailSender).send(any(SimpleMailMessage.class));

        assertThatCode(() -> emailService.sendPasswordResetCode(email, code))
                .doesNotThrowAnyException();

        verify(mailSender, times(1)).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendEmail_shouldNotThrowExceptionWhenMailFails() {
        String email = "user@test.com";
        String code = "123456";

        doThrow(new MailException("SMTP error") {}).when(mailSender).send(any(SimpleMailMessage.class));

        // Should not throw exception - it catches and logs
        assertThatCode(() -> emailService.sendVerificationCode(email, code))
                .doesNotThrowAnyException();
    }
}
