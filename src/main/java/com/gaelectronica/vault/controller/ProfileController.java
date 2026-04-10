package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.dto.ChangePasswordRequest;
import com.gaelectronica.vault.dto.UpdateProfileRequest;
import com.gaelectronica.vault.dto.UserProfileResponse;
import com.gaelectronica.vault.model.AuditAction;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.service.AuditLogService;
import com.gaelectronica.vault.service.AuthService;
import com.gaelectronica.vault.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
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
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Perfil de Usuario", description = "Endpoints para actualizar perfil y cambiar contraseña del usuario autenticado")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/v1/profile")
public class ProfileController {

    private final UserService userService;
    private final AuthService authService;
    private final AuditLogService auditLogService;

    public ProfileController(UserService userService, AuthService authService, AuditLogService auditLogService) {
        this.userService = userService;
        this.authService = authService;
        this.auditLogService = auditLogService;
    }

    @Operation(
            summary = "Actualizar nombre",
            description = "Actualiza el nombre completo del usuario autenticado."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Nombre actualizado",
                    content = @Content(schema = @Schema(implementation = UserProfileResponse.class))),
            @ApiResponse(responseCode = "400", description = "Nombre inválido"),
            @ApiResponse(responseCode = "403", description = "No autenticado")
    })
    @PutMapping("/name")
    public ResponseEntity<UserProfileResponse> updateName(@Valid @RequestBody UpdateProfileRequest request,
                                                           HttpServletRequest httpRequest) {
        Long userId = getAuthenticatedUserId();
        userService.updateProfile(userId, request.getFullName());

        User user = getAuthenticatedUser();
        auditLogService.log(user, AuditAction.PROFILE_UPDATED, "User", userId,
                String.format("Nombre actualizado a: %s", request.getFullName()),
                AuditLogService.extractIpAddress(httpRequest),
                AuditLogService.extractUserAgent(httpRequest));

        return ResponseEntity.ok(authService.getUserProfile(user));
    }

    @Operation(
            summary = "Cambiar contraseña",
            description = "Cambia la contraseña del usuario autenticado verificando la contraseña actual."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Contraseña actualizada"),
            @ApiResponse(responseCode = "400", description = "Contraseña actual incorrecta o nueva contraseña inválida"),
            @ApiResponse(responseCode = "403", description = "No autenticado")
    })
    @PutMapping("/password")
    public ResponseEntity<Map<String, Object>> changePassword(@Valid @RequestBody ChangePasswordRequest request,
                                                               HttpServletRequest httpRequest) {
        Long userId = getAuthenticatedUserId();
        userService.changePassword(userId, request.getCurrentPassword(), request.getNewPassword());

        User user = getAuthenticatedUser();
        auditLogService.log(user, AuditAction.PASSWORD_CHANGED, "User", userId,
                "Contraseña cambiada",
                AuditLogService.extractIpAddress(httpRequest),
                AuditLogService.extractUserAgent(httpRequest));

        return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Contraseña actualizada correctamente"
        ));
    }

    private Long getAuthenticatedUserId() {
        User user = getAuthenticatedUser();
        return user.getId();
    }

    private User getAuthenticatedUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User)) {
            throw new IllegalArgumentException("Usuario no autenticado");
        }
        return (User) authentication.getPrincipal();
    }
}
