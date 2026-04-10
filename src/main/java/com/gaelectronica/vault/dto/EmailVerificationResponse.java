package com.gaelectronica.vault.dto;

public class EmailVerificationResponse {

    private boolean success;
    private String message;
    private boolean verified;

    public EmailVerificationResponse() {
    }

    public EmailVerificationResponse(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public EmailVerificationResponse(boolean success, String message, boolean verified) {
        this.success = success;
        this.message = message;
        this.verified = verified;
    }

    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public boolean isVerified() {
        return verified;
    }

    public void setVerified(boolean verified) {
        this.verified = verified;
    }
}
