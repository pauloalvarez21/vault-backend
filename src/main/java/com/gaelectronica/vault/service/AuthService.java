package com.gaelectronica.vault.service;

import com.gaelectronica.vault.dto.LoginResponse;
import com.gaelectronica.vault.dto.TokenRefreshResponse;
import com.gaelectronica.vault.dto.UserProfileResponse;
import com.gaelectronica.vault.dto.UserProfileResponse.AccountInfo;
import com.gaelectronica.vault.exception.EmailNotVerifiedException;
import com.gaelectronica.vault.model.AuditAction;
import com.gaelectronica.vault.model.RefreshToken;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.repository.UserRepository;
import com.gaelectronica.vault.security.JwtTokenProvider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RefreshTokenService refreshTokenService;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       RefreshTokenService refreshTokenService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.refreshTokenService = refreshTokenService;
        this.auditLogService = auditLogService;
    }

    public LoginResponse authenticate(String email, String password, String ipAddress, String userAgent) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Credenciales inválidas"));

        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            auditLogService.log(user, AuditAction.LOGIN_FAILED, "Login fallido", ipAddress, userAgent);
            throw new IllegalArgumentException("Credenciales inválidas");
        }

        if (!user.isEmailVerified()) {
            throw new EmailNotVerifiedException("Email no verificado. Por favor verifica tu cuenta primero.");
        }

        String accessToken = jwtTokenProvider.generateToken(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        
        auditLogService.log(user, AuditAction.LOGIN_SUCCESS, "Login exitoso", ipAddress, userAgent);
        
        return new LoginResponse(accessToken, refreshToken.getToken());
    }

    public TokenRefreshResponse refreshToken(String refreshToken, String ipAddress, String userAgent) {
        RefreshToken storedRefreshToken = refreshTokenService.findByToken(refreshToken);
        refreshTokenService.verifyExpiration(storedRefreshToken);
        storedRefreshToken.setRevoked(true);
        refreshTokenService.revokeToken(storedRefreshToken);

        User user = storedRefreshToken.getUser();
        String accessToken = jwtTokenProvider.generateToken(user);
        RefreshToken newRefreshToken = refreshTokenService.createRefreshToken(user);

        auditLogService.log(user, AuditAction.TOKEN_REFRESHED, "Token refrescado", ipAddress, userAgent);

        return new TokenRefreshResponse(accessToken, newRefreshToken.getToken());
    }

    public void revokeRefreshToken(String refreshToken) {
        RefreshToken storedRefreshToken = refreshTokenService.findByToken(refreshToken);
        auditLogService.log(storedRefreshToken.getUser(), AuditAction.LOGOUT, "Logout", null, null);
        refreshTokenService.revokeToken(storedRefreshToken);
    }

    public UserProfileResponse getUserProfile(User user) {
        Account account = user.getAccount();
        AccountInfo accountInfo = new AccountInfo(
                account.getId(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt()
        );
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                accountInfo
        );
    }
}
