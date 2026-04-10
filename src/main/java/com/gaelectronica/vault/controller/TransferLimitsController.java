package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.dto.TransferLimitResponse;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.service.TransferLimitService;
import com.gaelectronica.vault.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Controller para consultar los límites de transferencia del usuario.
 */
@Tag(name = "Límites de Transferencia", description = "Endpoints para consultar límites de transferencia diarios y mensuales")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/v1/profile/transfer-limits")
public class TransferLimitsController {

    private final TransferLimitService transferLimitService;

    public TransferLimitsController(TransferLimitService transferLimitService) {
        this.transferLimitService = transferLimitService;
    }

    @Operation(
            summary = "Obtener límites de transferencia",
            description = "Retorna los límites configurados para el usuario (diario, mensual, por transacción) " +
                    "junto con el monto transferido hoy y este mes."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Límites obtenidos exitosamente",
                    content = @Content(schema = @Schema(implementation = TransferLimitResponse.class))),
            @ApiResponse(responseCode = "403", description = "No autenticado")
    })
    @GetMapping
    public ResponseEntity<TransferLimitResponse> getTransferLimits() {
        Long userId = getAuthenticatedUserId();
        var limits = transferLimitService.getOrCreateLimit(userId);

        BigDecimal transferredToday = transferLimitService.getTransferAmountToday(userId);
        BigDecimal transferredThisMonth = transferLimitService.getTransferAmountThisMonth(userId);

        TransferLimitResponse response = new TransferLimitResponse(
                limits.getDailyLimit(),
                limits.getMonthlyLimit(),
                limits.getSingleTransactionLimit(),
                transferredToday,
                transferredThisMonth
        );

        return ResponseEntity.ok(response);
    }

    private Long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof User)) {
            throw new IllegalArgumentException("Usuario no autenticado");
        }
        return ((User) authentication.getPrincipal()).getId();
    }
}
