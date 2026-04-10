package com.gaelectronica.vault.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class UserRegistrationResponse {

    private Long userId;
    private String fullName;
    private String email;
    private Long accountId;
    private String accountNumber;
    private BigDecimal accountBalance;
    private LocalDateTime accountCreatedAt;

    public UserRegistrationResponse() {
    }

    public UserRegistrationResponse(Long userId, String fullName, String email, Long accountId, String accountNumber, BigDecimal accountBalance, LocalDateTime accountCreatedAt) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.accountId = accountId;
        this.accountNumber = accountNumber;
        this.accountBalance = accountBalance;
        this.accountCreatedAt = accountCreatedAt;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public Long getAccountId() {
        return accountId;
    }

    public void setAccountId(Long accountId) {
        this.accountId = accountId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public BigDecimal getAccountBalance() {
        return accountBalance;
    }

    public void setAccountBalance(BigDecimal accountBalance) {
        this.accountBalance = accountBalance;
    }

    public LocalDateTime getAccountCreatedAt() {
        return accountCreatedAt;
    }

    public void setAccountCreatedAt(LocalDateTime accountCreatedAt) {
        this.accountCreatedAt = accountCreatedAt;
    }
}
