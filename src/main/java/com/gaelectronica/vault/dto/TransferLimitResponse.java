package com.gaelectronica.vault.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * DTO para respuesta de información de límites de transferencia.
 */
public class TransferLimitResponse {

    private BigDecimal dailyLimit;
    private BigDecimal monthlyLimit;
    private BigDecimal singleTransactionLimit;
    private BigDecimal transferredToday;
    private BigDecimal transferredThisMonth;

    public TransferLimitResponse(BigDecimal dailyLimit, BigDecimal monthlyLimit, BigDecimal singleTransactionLimit,
                                  BigDecimal transferredToday, BigDecimal transferredThisMonth) {
        this.dailyLimit = dailyLimit;
        this.monthlyLimit = monthlyLimit;
        this.singleTransactionLimit = singleTransactionLimit;
        this.transferredToday = transferredToday;
        this.transferredThisMonth = transferredThisMonth;
    }

    public BigDecimal getDailyLimit() {
        return dailyLimit;
    }

    public void setDailyLimit(BigDecimal dailyLimit) {
        this.dailyLimit = dailyLimit;
    }

    public BigDecimal getMonthlyLimit() {
        return monthlyLimit;
    }

    public void setMonthlyLimit(BigDecimal monthlyLimit) {
        this.monthlyLimit = monthlyLimit;
    }

    public BigDecimal getSingleTransactionLimit() {
        return singleTransactionLimit;
    }

    public void setSingleTransactionLimit(BigDecimal singleTransactionLimit) {
        this.singleTransactionLimit = singleTransactionLimit;
    }

    public BigDecimal getTransferredToday() {
        return transferredToday;
    }

    public void setTransferredToday(BigDecimal transferredToday) {
        this.transferredToday = transferredToday;
    }

    public BigDecimal getTransferredThisMonth() {
        return transferredThisMonth;
    }

    public void setTransferredThisMonth(BigDecimal transferredThisMonth) {
        this.transferredThisMonth = transferredThisMonth;
    }
}
