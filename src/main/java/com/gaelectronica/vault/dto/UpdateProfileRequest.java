package com.gaelectronica.vault.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * DTO para actualizar el nombre completo del usuario.
 */
public class UpdateProfileRequest {

    @NotBlank(message = "El nombre completo es obligatorio")
    private String fullName;

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }
}
