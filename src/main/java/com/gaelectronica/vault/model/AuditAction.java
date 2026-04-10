package com.gaelectronica.vault.model;

/**
 * Acciones de auditoría registradas en el sistema.
 */
public enum AuditAction {
    // Autenticación
    LOGIN_SUCCESS,
    LOGIN_FAILED,
    LOGOUT,
    TOKEN_REFRESHED,
    
    // Registro y verificación
    USER_REGISTERED,
    EMAIL_VERIFIED,
    PASSWORD_RESET_REQUESTED,
    PASSWORD_RESET_COMPLETED,
    
    // Perfil
    PROFILE_UPDATED,
    PASSWORD_CHANGED,
    
    // Cuentas
    ACCOUNT_CREATED,
    
    // Transacciones
    TRANSACTION_CREATED,
    TRANSFER_EXECUTED,
    
    // Seguridad
    RATE_LIMIT_EXCEEDED,
    ACCOUNT_LOCKED
}
