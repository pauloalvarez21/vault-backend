package com.gaelectronica.vault.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class UserProfileResponse {

    private Long userId;
    private String fullName;
    private String email;
    private AccountInfo account;

    public UserProfileResponse() {
    }

    public UserProfileResponse(Long userId, String fullName, String email, AccountInfo account) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.account = account;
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

    public AccountInfo getAccount() {
        return account;
    }

    public void setAccount(AccountInfo account) {
        this.account = account;
    }

    public static class AccountInfo {

        private Long accountId;
        private String accountNumber;
        private BigDecimal balance;
        private String status;
        private LocalDateTime createdAt;

        public AccountInfo() {
        }

        public AccountInfo(Long accountId, String accountNumber, BigDecimal balance, String status, LocalDateTime createdAt) {
            this.accountId = accountId;
            this.accountNumber = accountNumber;
            this.balance = balance;
            this.status = status;
            this.createdAt = createdAt;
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

        public BigDecimal getBalance() {
            return balance;
        }

        public void setBalance(BigDecimal balance) {
            this.balance = balance;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }

        public LocalDateTime getCreatedAt() {
            return createdAt;
        }

        public void setCreatedAt(LocalDateTime createdAt) {
            this.createdAt = createdAt;
        }
    }
}
