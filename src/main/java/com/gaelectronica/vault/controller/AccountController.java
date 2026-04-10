package com.gaelectronica.vault.controller;

import com.gaelectronica.vault.dto.AccountResponse;
import com.gaelectronica.vault.dto.TransactionRequest;
import com.gaelectronica.vault.dto.TransactionResponse;
import com.gaelectronica.vault.dto.TransferRequest;
import com.gaelectronica.vault.dto.TransferResponse;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.service.AccountService;
import com.gaelectronica.vault.service.ExportService;
import com.gaelectronica.vault.service.TransactionService;
import com.gaelectronica.vault.service.TransferService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Cuentas y Transacciones", description = "Operaciones bancarias: depósitos, retiros, transferencias y consultas")
@SecurityRequirement(name = "Bearer Authentication")
@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;
    private final TransactionService transactionService;
    private final TransferService transferService;
    private final ExportService exportService;

    public AccountController(AccountService accountService, TransactionService transactionService, TransferService transferService, ExportService exportService) {
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.transferService = transferService;
        this.exportService = exportService;
    }

    @Operation(
            summary = "Crear transacción",
            description = "Crea un depósito (CREDIT) o retiro (DEBIT) en la cuenta. " +
                    "El balance se actualiza automáticamente. Requiere ser dueño de la cuenta."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Transacción creada",
                    content = @Content(schema = @Schema(implementation = TransactionResponse.class))),
            @ApiResponse(responseCode = "400", description = "Monto inválido o saldo insuficiente"),
            @ApiResponse(responseCode = "403", description = "Cuenta no pertenece al usuario")
    })
    @PostMapping("/{accountId}/transactions")
    public ResponseEntity<TransactionResponse> createTransaction(
            @Parameter(description = "ID de la cuenta") @PathVariable Long accountId,
            @Valid @RequestBody TransactionRequest request) {
        var transaction = transactionService.createTransaction(accountId, request);
        TransactionResponse response = new TransactionResponse(
                transaction.getId(),
                transaction.getType(),
                transaction.getAmount(),
                transaction.getBalanceAfter(),
                transaction.getCreatedAt(),
                transaction.getDescription());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Listar transacciones",
            description = "Obtiene todas las transacciones de la cuenta ordenadas por fecha descendente."
    )
    @GetMapping("/{accountId}/transactions")
    public ResponseEntity<List<TransactionResponse>> listTransactions(@PathVariable Long accountId) {
        var transactions = transactionService.findByAccount(accountId);
        List<TransactionResponse> response = transactions.stream()
                .map(tx -> new TransactionResponse(
                        tx.getId(),
                        tx.getType(),
                        tx.getAmount(),
                        tx.getBalanceAfter(),
                        tx.getCreatedAt(),
                        tx.getDescription()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @Operation(
            summary = "Listar transacciones (paginado)",
            description = "Obtiene transacciones paginadas. Default: 20 por página."
    )
    @GetMapping("/{accountId}/transactions/paged")
    public ResponseEntity<Page<TransactionResponse>> listTransactionsPaged(
            @PathVariable Long accountId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        var transactionsPage = transactionService.findByAccountPaged(accountId, pageable);
        return ResponseEntity.ok(transactionsPage.map(tx -> new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getCreatedAt(),
                tx.getDescription())));
    }

    @Operation(
            summary = "Buscar transacciones (con filtros)",
            description = "Busca transacciones con filtros opcionales: tipo, rango de fechas, rango de montos y descripción. " +
                    "Solo se aplican los filtros proporcionados. Los parámetros de fecha deben estar en formato ISO (yyyy-MM-ddTHH:mm:ss)."
    )
    @GetMapping("/{accountId}/transactions/search")
    public ResponseEntity<Page<TransactionResponse>> searchTransactions(
            @PathVariable Long accountId,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false) BigDecimal minAmount,
            @RequestParam(required = false) BigDecimal maxAmount,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        var pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());

        // Parsear tipo si se proporciona
        com.gaelectronica.vault.model.TransactionType txType = null;
        if (type != null && !type.isBlank()) {
            try {
                txType = com.gaelectronica.vault.model.TransactionType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().build();
            }
        }

        // Parsear fechas si se proporcionan
        java.time.LocalDateTime startDateTime = null;
        java.time.LocalDateTime endDateTime = null;

        if (startDate != null && !startDate.isBlank()) {
            startDateTime = java.time.LocalDateTime.parse(startDate);
        }
        if (endDate != null && !endDate.isBlank()) {
            endDateTime = java.time.LocalDateTime.parse(endDate);
        }

        var transactionsPage = transactionService.findByAccountWithFilters(
                accountId, txType, startDateTime, endDateTime,
                minAmount, maxAmount, description, pageable);

        return ResponseEntity.ok(transactionsPage.map(tx -> new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getCreatedAt(),
                tx.getDescription())));
    }

    @Operation(
            summary = "Transacciones con contraparte",
            description = "Lista transacciones incluyendo información de la contraparte para transferencias."
    )
    @GetMapping("/{accountId}/transactions/detailed")
    public ResponseEntity<List<TransactionResponse>> listTransactionsWithCounterparty(@PathVariable Long accountId) {
        var transactions = transactionService.getTransactionsWithCounterparty(accountId);
        return ResponseEntity.ok(transactions);
    }

    @Operation(
            summary = "Transferir fondos",
            description = "Transfiere fondos de esta cuenta a otra. Se crean transacciones DEBIT/CREDIT en ambas cuentas. " +
                    "No se permite transferir a la misma cuenta."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Transferencia exitosa",
                    content = @Content(schema = @Schema(implementation = TransferResponse.class))),
            @ApiResponse(responseCode = "400", description = "Saldo insuficiente, auto-transferencia o destino no encontrado")
    })
    @PostMapping("/{accountId}/transfer")
    public ResponseEntity<TransferResponse> transfer(@PathVariable Long accountId,
                                                      @Valid @RequestBody TransferRequest request) {
        var transfer = transferService.transfer(accountId, request);
        return ResponseEntity.ok(transfer);
    }

    @Operation(
            summary = "Resumen de cuenta",
            description = "Obtiene información básica de la cuenta: número, balance, estado. " +
                    "Verifica que la cuenta pertenezca al usuario autenticado."
    )
    @GetMapping("/{accountId}/summary")
    public ResponseEntity<AccountResponse> getAccountSummary(@PathVariable Long accountId) {
        var account = accountService.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada"));

        // Verify ownership
        var userId = getUserIdFromContext();
        if (!account.getUser().getId().equals(userId)) {
            return ResponseEntity.status(403).build();
        }

        var response = new AccountResponse(
                account.getId(),
                account.getAccountNumber(),
                account.getBalance(),
                account.getStatus(),
                account.getCreatedAt()
        );
        return ResponseEntity.ok(response);
    }

    private Long getUserIdFromContext() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof com.gaelectronica.vault.model.User)) {
            throw new IllegalArgumentException("Usuario no autenticado");
        }
        return ((com.gaelectronica.vault.model.User) authentication.getPrincipal()).getId();
    }

    @Operation(
            summary = "Exportar extracto a PDF",
            description = "Genera un PDF con el extracto de transacciones de la cuenta. " +
                    "Opcionalmente se puede filtrar por rango de fechas usando startDate y endDate en formato ISO."
    )
    @GetMapping("/{accountId}/statement/pdf")
    public ResponseEntity<byte[]> exportToPdf(
            @PathVariable Long accountId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) throws Exception {

        var account = accountService.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada"));

        var userId = getUserIdFromContext();
        if (!account.getUser().getId().equals(userId)) {
            return ResponseEntity.status(403).build();
        }

        List<com.gaelectronica.vault.model.Transaction> transactions;
        String periodStart = startDate != null ? startDate : "Inicio";
        String periodEnd = endDate != null ? endDate : "Actual";

        if (startDate != null || endDate != null) {
            java.time.LocalDateTime start = startDate != null ? java.time.LocalDateTime.parse(startDate) : java.time.LocalDateTime.now().minusYears(1);
            java.time.LocalDateTime end = endDate != null ? java.time.LocalDateTime.parse(endDate) : java.time.LocalDateTime.now();
            var pageable = org.springframework.data.domain.PageRequest.of(0, 10000, Sort.by("createdAt").descending());
            var page = transactionService.findByAccountWithFilters(accountId, null, start, end, null, null, null, pageable);
            transactions = page.getContent();
        } else {
            transactions = transactionService.findByAccount(accountId);
        }

        byte[] pdfBytes = exportService.generatePdfStatement(account, transactions, periodStart, periodEnd);

        String filename = "extracto_" + account.getAccountNumber() + "_" + java.time.LocalDate.now() + ".pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(pdfBytes.length)
                .body(pdfBytes);
    }

    @Operation(
            summary = "Exportar extracto a CSV",
            description = "Genera un CSV con el extracto de transacciones de la cuenta. " +
                    "Opcionalmente se puede filtrar por rango de fechas."
    )
    @GetMapping("/{accountId}/statement/csv")
    public ResponseEntity<byte[]> exportToCsv(
            @PathVariable Long accountId,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate) throws Exception {

        var account = accountService.findById(accountId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada"));

        var userId = getUserIdFromContext();
        if (!account.getUser().getId().equals(userId)) {
            return ResponseEntity.status(403).build();
        }

        List<com.gaelectronica.vault.model.Transaction> transactions;
        String periodStart = startDate != null ? startDate : "Inicio";
        String periodEnd = endDate != null ? endDate : "Actual";

        if (startDate != null || endDate != null) {
            java.time.LocalDateTime start = startDate != null ? java.time.LocalDateTime.parse(startDate) : java.time.LocalDateTime.now().minusYears(1);
            java.time.LocalDateTime end = endDate != null ? java.time.LocalDateTime.parse(endDate) : java.time.LocalDateTime.now();
            var pageable = org.springframework.data.domain.PageRequest.of(0, 10000, Sort.by("createdAt").descending());
            var page = transactionService.findByAccountWithFilters(accountId, null, start, end, null, null, null, pageable);
            transactions = page.getContent();
        } else {
            transactions = transactionService.findByAccount(accountId);
        }

        byte[] csvBytes = exportService.generateCsvStatement(account, transactions, periodStart, periodEnd);

        String filename = "extracto_" + account.getAccountNumber() + "_" + java.time.LocalDate.now() + ".csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv"))
                .contentLength(csvBytes.length)
                .body(csvBytes);
    }
}
