package com.gaelectronica.vault.exception;

/**
 * Excepción lanzada cuando se excede el límite de intentos de login.
 */
public class RateLimitExceededException extends RuntimeException {

    private final int maxAttempts;
    private final long retryAfterSeconds;

    public RateLimitExceededException(int maxAttempts, long retryAfterSeconds) {
        super(String.format(
                "Demasiados intentos de login. Intente nuevamente en %d segundos.",
                retryAfterSeconds
        ));
        this.maxAttempts = maxAttempts;
        this.retryAfterSeconds = retryAfterSeconds;
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
