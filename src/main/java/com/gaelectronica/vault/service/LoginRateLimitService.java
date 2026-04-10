package com.gaelectronica.vault.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Servicio para limitar los intentos de login por IP.
 * Previene ataques de fuerza bruta limitando el número de intentos
 * fallidos en una ventana de tiempo.
 */
@Service
public class LoginRateLimitService {

    private static final Logger logger = LoggerFactory.getLogger(LoginRateLimitService.class);

    // Key: IP address, Value: AttemptInfo
    private final Map<String, AttemptInfo> loginAttempts = new ConcurrentHashMap<>();

    @Value("${app.rate-limit.login.max-attempts:5}")
    private int maxAttempts;

    @Value("${app.rate-limit.login.window-minutes:5}")
    private int windowMinutes;

    /**
     * Registra un intento fallido de login para la IP dada.
     */
    public void recordFailedAttempt(String ip) {
        cleanupExpiredEntries();
        
        AttemptInfo info = loginAttempts.computeIfAbsent(ip, k -> new AttemptInfo());
        info.incrementAttempts();
        info.setLastAttemptTime(LocalDateTime.now());
        
        logger.warn("Intento fallido de login desde IP: {} ({} de {} permitidos)", 
                ip, info.getAttempts(), maxAttempts);
    }

    /**
     * Verifica si la IP ha excedido el límite de intentos.
     * 
     * @return true si está bloqueado, false si puede continuar
     */
    public boolean isRateLimited(String ip) {
        cleanupExpiredEntries();
        
        AttemptInfo info = loginAttempts.get(ip);
        if (info == null) {
            return false;
        }

        // Verificar si la ventana de tiempo ha expirado
        if (info.isExpired(windowMinutes)) {
            loginAttempts.remove(ip);
            return false;
        }

        boolean limited = info.getAttempts() >= maxAttempts;
        if (limited) {
            logger.warn("Rate limit excedido para IP: {} ({} intentos)", ip, info.getAttempts());
        }
        
        return limited;
    }

    /**
     * Resetea los intentos para una IP (login exitoso).
     */
    public void resetAttempts(String ip) {
        loginAttempts.remove(ip);
        logger.info("Intentos reseteados para IP: {}", ip);
    }

    /**
     * Obtiene información sobre los intentos actuales para una IP.
     */
    public RateLimitInfo getRateLimitInfo(String ip) {
        AttemptInfo info = loginAttempts.get(ip);
        if (info == null) {
            return new RateLimitInfo(0, maxAttempts, 0);
        }

        int remaining = Math.max(0, maxAttempts - info.getAttempts());
        long retryAfterSeconds = 0;
        
        if (!info.isExpired(windowMinutes)) {
            retryAfterSeconds = java.time.Duration.between(
                    info.getLastAttemptTime(), 
                    LocalDateTime.now()
            ).getSeconds();
            retryAfterSeconds = Math.max(0, (windowMinutes * 60) - retryAfterSeconds);
        }

        return new RateLimitInfo(info.getAttempts(), maxAttempts, retryAfterSeconds);
    }

    /**
     * Limpia entradas expiradas para evitar memory leaks.
     */
    private void cleanupExpiredEntries() {
        if (loginAttempts.size() > 1000) {
            LocalDateTime cutoff = LocalDateTime.now().minusMinutes(windowMinutes);
            loginAttempts.entrySet().removeIf(entry -> 
                    entry.getValue().getLastAttemptTime().isBefore(cutoff));
            logger.debug("Limpieza de rate limit: {} entradas restantes", loginAttempts.size());
        }
    }

    /**
     * Información de un intento de login.
     */
    private static class AttemptInfo {
        private int attempts = 0;
        private LocalDateTime lastAttemptTime;

        public void incrementAttempts() {
            this.attempts++;
        }

        public int getAttempts() {
            return attempts;
        }

        public LocalDateTime getLastAttemptTime() {
            return lastAttemptTime;
        }

        public void setLastAttemptTime(LocalDateTime lastAttemptTime) {
            this.lastAttemptTime = lastAttemptTime;
        }

        public boolean isExpired(int windowMinutes) {
            if (lastAttemptTime == null) {
                return true;
            }
            return LocalDateTime.now().isAfter(lastAttemptTime.plusMinutes(windowMinutes));
        }
    }

    /**
     * Información pública del rate limit.
     */
    public record RateLimitInfo(int attempts, int maxAttempts, long retryAfterSeconds) {
    }
}
