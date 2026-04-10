package com.gaelectronica.vault.exception;

/**
 * Excepción lanzada cuando se excede un límite de transferencia.
 */
public class TransferLimitExceededException extends RuntimeException {

    private final String limitType;
    private final java.math.BigDecimal amount;
    private final java.math.BigDecimal limit;

    public TransferLimitExceededException(String limitType, java.math.BigDecimal amount, java.math.BigDecimal limit) {
        super(String.format("Límite de transferencia excedido: %s. Monto: %s, Límite: %s",
                limitType, amount, limit));
        this.limitType = limitType;
        this.amount = amount;
        this.limit = limit;
    }

    public String getLimitType() {
        return limitType;
    }

    public java.math.BigDecimal getAmount() {
        return amount;
    }

    public java.math.BigDecimal getLimit() {
        return limit;
    }
}
