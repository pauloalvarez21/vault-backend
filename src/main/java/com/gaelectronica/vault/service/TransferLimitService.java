package com.gaelectronica.vault.service;

import com.gaelectronica.vault.exception.TransferLimitExceededException;
import com.gaelectronica.vault.model.TransferLimit;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.TransferLimitRepository;
import com.gaelectronica.vault.repository.TransactionRepository;
import com.gaelectronica.vault.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;

/**
 * Servicio para verificar y gestionar los límites de transferencia.
 */
@Service
public class TransferLimitService {

    private final TransferLimitRepository transferLimitRepository;
    private final TransactionRepository transactionRepository;
    private final UserRepository userRepository;

    public TransferLimitService(TransferLimitRepository transferLimitRepository,
                                TransactionRepository transactionRepository,
                                UserRepository userRepository) {
        this.transferLimitRepository = transferLimitRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Obtiene o crea los límites para un usuario.
     */
    @Transactional
    public TransferLimit getOrCreateLimit(Long userId) {
        return transferLimitRepository.findByUserId(userId)
                .orElseGet(() -> {
                    // Crear límites por defecto si no existen
                    User user = userRepository.findById(userId)
                            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
                    TransferLimit newLimit = new TransferLimit(user);
                    return transferLimitRepository.save(newLimit);
                });
    }

    /**
     * Verifica si una transferencia excede los límites del usuario.
     * Lanza TransferLimitExceededException si se excede algún límite.
     */
    @Transactional
    public void validateTransfer(Long userId, BigDecimal amount) {
        TransferLimit limit = getOrCreateLimit(userId);
        if (limit == null) {
            // Sin límites configurados: no hay restricción
            return;
        }

        // 1. Verificar límite por transacción individual
        if (amount.compareTo(limit.getSingleTransactionLimit()) > 0) {
            throw new TransferLimitExceededException(
                    "Límite por transacción",
                    amount,
                    limit.getSingleTransactionLimit()
            );
        }

        // 2. Verificar límite diario
        BigDecimal todayTransfers = getTransferAmountToday(userId);
        BigDecimal newDailyTotal = todayTransfers.add(amount);
        if (newDailyTotal.compareTo(limit.getDailyLimit()) > 0) {
            throw new TransferLimitExceededException(
                    "Límite diario",
                    newDailyTotal,
                    limit.getDailyLimit()
            );
        }

        // 3. Verificar límite mensual
        BigDecimal monthTransfers = getTransferAmountThisMonth(userId);
        BigDecimal newMonthlyTotal = monthTransfers.add(amount);
        if (newMonthlyTotal.compareTo(limit.getMonthlyLimit()) > 0) {
            throw new TransferLimitExceededException(
                    "Límite mensual",
                    newMonthlyTotal,
                    limit.getMonthlyLimit()
            );
        }
    }

    /**
     * Calcula el total transferido por el usuario en el día actual.
     */
    public BigDecimal getTransferAmountToday(Long userId) {
        LocalDateTime startOfDay = LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime endOfDay = LocalDateTime.now().toLocalDate().atTime(23, 59, 59);
        return transactionRepository.findTotalTransferAmountByUserAndDateRange(userId, startOfDay, endOfDay);
    }

    /**
     * Calcula el total transferido por el usuario en el mes actual.
     */
    public BigDecimal getTransferAmountThisMonth(Long userId) {
        LocalDateTime startOfMonth = LocalDateTime.now().toLocalDate().with(TemporalAdjusters.firstDayOfMonth()).atStartOfDay();
        LocalDateTime endOfMonth = LocalDateTime.now().toLocalDate().with(TemporalAdjusters.lastDayOfMonth()).atTime(23, 59, 59);
        return transactionRepository.findTotalTransferAmountByUserAndDateRange(userId, startOfMonth, endOfMonth);
    }

    /**
     * Actualiza los límites de un usuario.
     */
    @Transactional
    public TransferLimit updateLimits(Long userId, BigDecimal dailyLimit, BigDecimal monthlyLimit, BigDecimal singleTransactionLimit) {
        TransferLimit limit = getOrCreateLimit(userId);

        if (dailyLimit != null) {
            limit.setDailyLimit(dailyLimit);
        }
        if (monthlyLimit != null) {
            limit.setMonthlyLimit(monthlyLimit);
        }
        if (singleTransactionLimit != null) {
            limit.setSingleTransactionLimit(singleTransactionLimit);
        }

        return transferLimitRepository.save(limit);
    }
}
