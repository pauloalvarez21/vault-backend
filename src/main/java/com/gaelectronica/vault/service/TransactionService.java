package com.gaelectronica.vault.service;

import com.gaelectronica.vault.dto.TransactionRequest;
import com.gaelectronica.vault.dto.TransactionResponse;
import com.gaelectronica.vault.model.Account;
import com.gaelectronica.vault.model.Transaction;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.model.TransactionType;
import com.gaelectronica.vault.repository.AccountRepository;
import com.gaelectronica.vault.repository.TransactionRepository;
import jakarta.transaction.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;

    public TransactionService(TransactionRepository transactionRepository, AccountRepository accountRepository) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
    }

    @Transactional
    public Transaction createTransaction(Long accountId, TransactionRequest request) {
        Long userId = getAuthenticatedUserId();
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada o no pertenece al usuario"));

        TransactionType type = TransactionType.valueOf(request.getType().toUpperCase());
        BigDecimal amount = request.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El monto debe ser mayor a cero");
        }

        BigDecimal newBalance = switch (type) {
            case CREDIT -> account.getBalance().add(amount);
            case DEBIT -> {
                if (account.getBalance().compareTo(amount) < 0) {
                    throw new IllegalArgumentException("Saldo insuficiente");
                }
                yield account.getBalance().subtract(amount);
            }
        };

        account.setBalance(newBalance);
        accountRepository.save(account);

        Transaction transaction = new Transaction(account, type, amount, newBalance, request.getDescription());
        return transactionRepository.save(transaction);
    }

    public List<Transaction> findByAccount(Long accountId) {
        Long userId = getAuthenticatedUserId();
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada o no pertenece al usuario"));
        return transactionRepository.findByAccountOrderByCreatedAtDesc(account);
    }

    public Page<Transaction> findByAccountPaged(Long accountId, Pageable pageable) {
        Long userId = getAuthenticatedUserId();
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada o no pertenece al usuario"));
        return transactionRepository.findByAccountOrderByCreatedAtDesc(account, pageable);
    }

    /**
     * Busca transacciones con filtros combinados.
     * Solo aplica los filtros que no son null.
     */
    public Page<Transaction> findByAccountWithFilters(Long accountId,
                                                       TransactionType type,
                                                       LocalDateTime startDate,
                                                       LocalDateTime endDate,
                                                       BigDecimal minAmount,
                                                       BigDecimal maxAmount,
                                                       String description,
                                                       Pageable pageable) {
        Long userId = getAuthenticatedUserId();
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada o no pertenece al usuario"));

        // Si todos los filtros son null, usar el método básico
        boolean hasFilters = type != null || startDate != null || endDate != null ||
                minAmount != null || maxAmount != null || description != null;

        if (!hasFilters) {
            return transactionRepository.findByAccountOrderByCreatedAtDesc(account, pageable);
        }

        return transactionRepository.findByAccountWithFilters(
                account, type, startDate, endDate, minAmount, maxAmount, description, pageable);
    }

    public List<TransactionResponse> getTransactionsWithCounterparty(Long accountId) {
        Long userId = getAuthenticatedUserId();
        Account account = accountRepository.findByIdAndUserId(accountId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Cuenta no encontrada o no pertenece al usuario"));

        List<Transaction> transactions = transactionRepository.findByAccountOrderByCreatedAtDesc(account);
        return transactions.stream()
                .map(tx -> mapToResponseWithCounterparty(tx, account))
                .collect(Collectors.toList());
    }

    private TransactionResponse mapToResponseWithCounterparty(Transaction tx, Account account) {
        String counterpartyName = null;
        String counterpartyAccountNumber = null;

        // For transfers, find the related transaction on the other account
        if (tx.getDescription() != null && tx.getDescription().matches("Transfer [a-f0-9]{8}.*")) {
            String transferId = tx.getDescription().substring(9, 17);

            List<Transaction> allTransactions = transactionRepository.findAll();
            for (Transaction other : allTransactions) {
                if (!other.getId().equals(tx.getId()) &&
                    other.getDescription() != null &&
                    other.getDescription().contains("Transfer " + transferId) &&
                    !other.getAccount().getId().equals(account.getId())) {
                    counterpartyName = other.getAccount().getUser().getFullName();
                    counterpartyAccountNumber = other.getAccount().getAccountNumber();
                    break;
                }
            }
        }

        return new TransactionResponse(
                tx.getId(),
                tx.getType(),
                tx.getAmount(),
                tx.getBalanceAfter(),
                tx.getCreatedAt(),
                tx.getDescription(),
                counterpartyName,
                counterpartyAccountNumber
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
