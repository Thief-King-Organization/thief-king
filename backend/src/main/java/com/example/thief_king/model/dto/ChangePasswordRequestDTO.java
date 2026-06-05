package com.example.thief_king.model.dto;

import com.example.thief_king.util.ValidationConstants;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

public record ChangePasswordRequestDTO(
    @NotBlank(message = "La contraseña actual es obligatoria.")
    String oldPassword,

    @NotBlank(message = "La nueva contraseña no puede estar vacía.")
    @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
    @Pattern(regexp = ValidationConstants.REGEX_PASSWORD, message = ValidationConstants.MSG_PASSWORD_COMPLEXITY)
    String newPassword,

    @NotBlank(message = "La confirmación de contraseña es obligatoria.")
    String confirmPassword
) {}