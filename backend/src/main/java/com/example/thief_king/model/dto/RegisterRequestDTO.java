package com.example.thief_king.model.dto;

import com.example.thief_king.util.ValidationConstants;

import jakarta.validation.constraints.*;


public record RegisterRequestDTO(
        @NotBlank(message = "El nombre no puede estar vacío.")
        @Size(max = 60, message = "El nombre no puede tener más de 60 caracteres.")
        @Pattern(regexp = ValidationConstants.REGEX_NAME, message = ValidationConstants.MSG_NAME_FORMAT)
        String nombre,

        @NotBlank(message = "Los apellidos no pueden estar vacíos.")
        @Size(max = 120, message = "Los apellidos no pueden tener más de 120 caracteres.")
        @Pattern(regexp = ValidationConstants.REGEX_NAME, message = ValidationConstants.MSG_NAME_FORMAT)
        String apellidos,

        @NotBlank(message = "El email no puede estar vacío.")
        @Email(message = "El correo electrónico no es válido.")
        @Size(max = 120, message = "El email no puede tener más de 120 caracteres.")
        @Pattern(regexp = ValidationConstants.REGEX_NO_SPACES, message = ValidationConstants.MSG_NO_SPACES)
        String email,

        @NotBlank(message = "La contraseña no puede estar vacía.")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
        @Pattern(regexp = ValidationConstants.REGEX_PASSWORD, message = ValidationConstants.MSG_PASSWORD_COMPLEXITY)
        String password,

        @NotBlank(message = "El alias no puede estar vacío.") 
        @Size(min = 3, max = 40, message = "El alias debe tener entre 3 y 40 caracteres.")
        @Pattern(regexp = ValidationConstants.REGEX_ALIAS, message = ValidationConstants.MSG_ALIAS_FORMAT)
        String alias
) {}