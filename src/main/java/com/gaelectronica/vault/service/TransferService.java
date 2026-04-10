package com.gaelectronica.vault.service;

import com.gaelectronica.vault.dto.TransferRequest;
import com.gaelectronica.vault.dto.TransferResponse;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.AuditAction;
import com.gaelectronica.vault.model.Transaction;
import com.gaelectronica.vault.model.TransactionType;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.AccountRepository;
import com.gaelectronica.vault.repository.TransactionRepository;
import jakarta.transaction.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.UUID;

@Service
public class TransferService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AuditLogService auditLogService;
    private final TransferLimitService transferLimitService;

    public TransferService(TransactionRepository transactionRepository, AccountRepository accountRepository, AuditLogService auditLogService, TransferLimitService transferLimitService) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.auditLogService = auditLogService;
        this.transferLimitService = transferLimitService;
    }

    @Transactional
    public TransferResponse transfer(Long sourceAccountId, TransferRequest request) {
        Long userId = getAuthenticatedUserId();

        // Verificar límites de transferencia
        transferLimitService.validateTransfer(userId, request.getAmount());

        Account sourceAccount = accountRepository.findByIdAndUserId(sourceAccountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta origen no encontrada o no pertenece al usuario"));

        if (sourceAccount.getBalance().compareTo(request.getAmount()) < 0) {
            throw new IllegalArgumentException("Saldo insuficiente para la transferencia");
        }

        Account destinationAccount = accountRepository.findByAccountNumber(request.getDestinationAccountNumber())
                .orElseThrow(() -> new IllegalArgumentException("Cuenta destino no encontrada"));

        if (sourceAccount.getId().equals(destinationAccount.getId())) {
            throw new IllegalArgumentException("No puedes transferir a tu propia cuenta");
        }

        String transferId = UUID.randomUUID().toString().substring(0, 8);
        String description = "Transfer " + transferId + (request.getDescription() != null ? " - " + request.getDescription() : "");

        // Debit from source
        BigDecimal newSourceBalance = sourceAccount.getBalance().subtract(request.getAmount());
        sourceAccount.setBalance(newSourceBalance);
        accountRepository.save(sourceAccount);

        Transaction debitTransaction = new Transaction(sourceAccount, TransactionType.DEBIT, request.getAmount(), newSourceBalance, description);
        transactionRepository.save(debitTransaction);

        // Credit to destination
        BigDecimal newDestBalance = destinationAccount.getBalance().add(request.getAmount());
        destinationAccount.setBalance(newDestBalance);
        accountRepository.save(destinationAccount);

        Transaction creditTransaction = new Transaction(destinationAccount, TransactionType.CREDIT, request.getAmount(), newDestBalance, description);
        transactionRepository.save(creditTransaction);

        // Audit log
        User sourceUser = sourceAccount.getUser();
        auditLogService.log(sourceUser, AuditAction.TRANSFER_EXECUTED, "Transfer", null,
                String.format("Transferencia de %s a %s: %s - Monto: %s",
                        sourceAccount.getAccountNumber(),
                        destinationAccount.getAccountNumber(),
                        request.getDescription(),
                        request.getAmount()),
                null, null);

        return new TransferResponse(
                debitTransaction.getId(),
                sourceAccount.getAccountNumber(),
                destinationAccount.getAccountNumber(),
                destinationAccount.getUser().getFullName(),
                request.getAmount(),
                newSourceBalance,
                debitTransaction.getCreatedAt(),
                request.getDescription()
        );
    }

    private Long getAuthenticatedUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getPrincipal() == null || !(authentication.getPrincipal() instanceof User)) {
            throw new IllegalArgumentException("Usuario no autenticado");
        }
        User user = (User) authentication.getPrincipal();
        return user.getId();
    }
}
