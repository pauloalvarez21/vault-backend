package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.dto.LoginRequest;
import com.gaelectronica.vault.dto.LoginResponse;
import com.gaelectronica.vault.dto.LogoutRequest;
import com.gaelectronica.vault.dto.RefreshTokenRequest;
import com.gaelectronica.vault.dto.TokenRefreshResponse;
import com.gaelectronica.vault.dto.UserProfileResponse;
import com.gaelectronica.vault.exception.RateLimitExceededException;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.security.JwtTokenProvider;
import com.gaelectronica.vault.security.TokenBlacklistService;
import com.gaelectronica.vault.service.AuthService;
import com.gaelectronica.vault.service.LoginRateLimitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "Autenticación", description = "Endpoints para login, refresh token, logout y perfil de usuario")
@RestController
@RequestMapping("/api/v1")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenProvider tokenProvider;
    private final TokenBlacklistService tokenBlacklistService;
    private final LoginRateLimitService rateLimitService;

    public AuthController(AuthService authService,
                          JwtTokenProvider tokenProvider,
                          TokenBlacklistService tokenBlacklistService,
                          LoginRateLimitService rateLimitService) {
        this.authService = authService;
        this.tokenProvider = tokenProvider;
        this.tokenBlacklistService = tokenBlacklistService;
        this.rateLimitService = rateLimitService;
    }

    @Operation(
            summary = "Iniciar sesión",
            description = "Autentica al usuario con email y contraseña. Retorna access token y refresh token. " +
                    "Sujeto a rate limiting (máx. 5 intentos por IP cada 5 minutos)."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Login exitoso",
                    content = @Content(schema = @Schema(implementation = LoginResponse.class))),
            @ApiResponse(responseCode = "400", description = "Credenciales inválidas o email no verificado"),
            @ApiResponse(responseCode = "429", description = "Demasiados intentos de login",
                    content = @Content(examples = @ExampleObject(value =
                            "{\"status\": 429, \"message\": \"Demasiados intentos. Intente en 287 segundos.\"}")))
    })
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request,
                                                HttpServletRequest httpRequest) {
        String clientIp = getClientIp(httpRequest);

        // Verificar rate limit
        if (rateLimitService.isRateLimited(clientIp)) {
            var rateInfo = rateLimitService.getRateLimitInfo(clientIp);
            throw new RateLimitExceededException(rateInfo.maxAttempts(), rateInfo.retryAfterSeconds());
        }

        try {
            String userAgent = httpRequest.getHeader("User-Agent");
            LoginResponse response = authService.authenticate(request.getEmail(), request.getPassword(), clientIp, userAgent);
            // Login exitoso: resetear intentos
            rateLimitService.resetAttempts(clientIp);
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | com.gaelectronica.vault.exception.EmailNotVerifiedException e) {
            // Login fallido: registrar intento
            rateLimitService.recordFailedAttempt(clientIp);
            throw e;
        }
    }

    @Operation(
            summary = "Refrescar token de acceso",
            description = "Obtiene un nuevo access token usando un refresh token válido. " +
                    "El refresh token anterior es revocado automáticamente."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Token refrescado exitosamente",
                    content = @Content(schema = @Schema(implementation = TokenRefreshResponse.class))),
            @ApiResponse(responseCode = "400", description = "Refresh token inválido, expirado o revocado")
    })
    @PostMapping("/refresh")
    public ResponseEntity<TokenRefreshResponse> refreshToken(@Valid @RequestBody RefreshTokenRequest request,
                                                              HttpServletRequest httpRequest) {
        String clientIp = getClientIp(httpRequest);
        String userAgent = httpRequest.getHeader("User-Agent");
        TokenRefreshResponse response = authService.refreshToken(request.getRefreshToken(), clientIp, userAgent);
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Cerrar sesión",
            description = "Invalida el access token (blacklist) y revoca el refresh token. " +
                    "El token de acceso se lee del header Authorization."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Logout exitoso"),
            @ApiResponse(responseCode = "400", description = "No se proporcionó token válido")
    })
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) LogoutRequest request, HttpServletRequest httpRequest) {
        String accessToken = getTokenFromRequest(httpRequest);
        boolean hasLoggedOut = false;

        if (accessToken != null && tokenProvider.validateToken(accessToken)) {
            long expiry = tokenProvider.getExpirationMillis(accessToken);
            tokenBlacklistService.blacklistToken(accessToken, expiry);
            hasLoggedOut = true;
        }

        if (request != null && request.getRefreshToken() != null) {
            try {
                authService.revokeRefreshToken(request.getRefreshToken());
                hasLoggedOut = true;
            } catch (IllegalArgumentException ignored) {
                // Ignore invalid refresh tokens during logout
            }
        }

        if (!hasLoggedOut) {
            return ResponseEntity.badRequest().build();
        }

        return ResponseEntity.ok().build();
    }

    @Operation(
            summary = "Obtener perfil del usuario",
            description = "Retorna la información del usuario autenticado incluyendo su cuenta bancaria. " +
                    "Requiere token JWT válido en el header Authorization."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Perfil obtenido exitosamente",
                    content = @Content(schema = @Schema(implementation = UserProfileResponse.class))),
            @ApiResponse(responseCode = "403", description = "No autenticado o token inválido")
    })
    @SecurityRequirement(name = "Bearer Authentication")
    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getProfile() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        User user = (User) authentication.getPrincipal();
        UserProfileResponse profile = authService.getUserProfile(user);
        return ResponseEntity.ok(profile);
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            // X-Forwarded-For puede tener múltiples IPs: tomar la primera
            return xForwardedFor.split(",")[0].trim();
        }

        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }

        return request.getRemoteAddr();
    }

    private String getTokenFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (bearerToken != null && bearerToken.startsWith("Bearer ")) {
            return bearerToken.substring(7);
        }
        return null;
    }
}
