package com.gaelectronica.vault.service;

import com.gaelectronica.vault.model.AuditAction;
import com.gaelectronica.vault.model.AuditLog;
import com.gaelectronica.vault.model.User;
import com.gaelectronica.vault.repository.AuditLogRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Servicio para registrar y consultar logs de auditoría.
 * Los logs se guardan en una transacción independiente para asegurar
 * que se persistan incluso si la transacción principal falla.
 */
@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    /**
     * Registra una acción de auditoría.
     * Se ejecuta en una transacción nueva para garantizar que el log se guarde
     * incluso si la transacción principal hace rollback.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(User user, AuditAction action, String entityType, Long entityId, String details, String ipAddress, String userAgent) {
        AuditLog auditLog = new AuditLog(user, action, entityType, entityId, details, ipAddress, userAgent);
        auditLogRepository.save(auditLog);
    }

    /**
     * Registra una acción sin información de entidad.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(User user, AuditAction action, String details, String ipAddress, String userAgent) {
        log(user, action, null, null, details, ipAddress, userAgent);
    }

    /**
     * Registra una acción simplificada (sin IP ni userAgent).
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void log(User user, AuditAction action, String details) {
        log(user, action, null, null, details, null, null);
    }

    /**
     * Consulta logs de un usuario con paginación.
     */
    public Page<AuditLog> findByUser(Long userId, Pageable pageable) {
        return auditLogRepository.findByUserId(userId, pageable);
    }

    /**
     * Consulta logs por tipo de acción.
     */
    public Page<AuditLog> findByAction(AuditAction action, Pageable pageable) {
        return auditLogRepository.findByAction(action, pageable);
    }

    /**
     * Consulta logs en un rango de fechas.
     */
    public Page<AuditLog> findByDateRange(LocalDateTime start, LocalDateTime end, Pageable pageable) {
        return auditLogRepository.findByTimestampBetween(start, end, pageable);
    }

    /**
     * Consulta logs de un usuario en un rango de fechas.
     */
    public Page<AuditLog> findByUserAndDateRange(Long userId, LocalDateTime start, LocalDateTime end, Pageable pageable) {
        return auditLogRepository.findByUserIdAndTimestampBetween(userId, start, end, pageable);
    }

    /**
     * Obtiene los últimos 10 logs de un usuario.
     */
    public java.util.List<AuditLog> findRecentByUser(Long userId) {
        return auditLogRepository.findTop10ByUserIdOrderByTimestampDesc(userId);
    }

    /**
     * Extrae la IP real del request (considerando proxies).
     */
    public static String extractIpAddress(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }

    /**
     * Extrae el User-Agent del request.
     */
    public static String extractUserAgent(HttpServletRequest request) {
        String ua = request.getHeader("User-Agent");
        return ua != null ? ua : "unknown";
    }
}
