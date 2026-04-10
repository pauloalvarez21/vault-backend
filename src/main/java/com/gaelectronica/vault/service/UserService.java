package com.gaelectronica.vault.service;

import com.gaelectronica.vault.dto.UserRegistrationRequest;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.AuditAction;
import com.gaelectronica.vault.model.TransferLimit;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.TransferLimitRepository;
import com.gaelectronica.vault.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final TransferLimitRepository transferLimitRepository;
    private final AccountService accountService;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final AuditLogService auditLogService;

    public UserService(UserRepository userRepository, TransferLimitRepository transferLimitRepository, AccountService accountService, PasswordEncoder passwordEncoder, EmailVerificationService emailVerificationService, AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.transferLimitRepository = transferLimitRepository;
        this.accountService = accountService;
        this.passwordEncoder = passwordEncoder;
        this.emailVerificationService = emailVerificationService;
        this.auditLogService = auditLogService;
    }

    public Account register(UserRegistrationRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            throw new IllegalArgumentException("El correo ya está registrado");
        }

        if (request.getDeviceId() != null && !request.getDeviceId().isBlank()) {
            if (userRepository.findByDeviceId(request.getDeviceId()).isPresent()) {
                throw new IllegalArgumentException("El dispositivo ya está registrado");
            }
        }

        User user = new User(request.getFullName(), request.getEmail(), passwordEncoder.encode(request.getPassword()));
        user.setDeviceId(request.getDeviceId());
        user.setDeviceName(request.getDeviceName());
        user.setDeviceOs(request.getDeviceOs());

        User savedUser = userRepository.save(user);
        Account account = accountService.createAccountForUser(savedUser);

        // Crear límites de transferencia por defecto
        TransferLimit transferLimit = new TransferLimit(savedUser);
        transferLimitRepository.save(transferLimit);

        // Generate and send verification code
        emailVerificationService.sendVerificationCode(request.getEmail());

        // Audit log
        auditLogService.log(savedUser, AuditAction.USER_REGISTERED, 
                String.format("Usuario registrado: %s (%s)", savedUser.getFullName(), savedUser.getEmail()),
                null, null);

        return account;
    }

    /**
     * Actualiza el nombre completo del usuario.
     */
    public User updateProfile(Long userId, String newFullName) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        user.setFullName(newFullName);
        return userRepository.save(user);
    }

    /**
     * Cambia la contraseña del usuario verificando la contraseña actual.
     */
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new IllegalArgumentException("La contraseña actual es incorrecta");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        auditLogService.log(user, AuditAction.PASSWORD_CHANGED, "Contraseña actualizada", null, null);
    }
}
