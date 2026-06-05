package com.example.thief_king.model.dto;

import com.example.thief_king.util.ValidationConstants;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateProfileRequestDTO(
    @Size(max = 60, message = "El nombre no puede superar los 60 caracteres.")
    @Pattern(regexp = ValidationConstants.REGEX_NAME, message = ValidationConstants.MSG_NAME_FORMAT)
    String nombre,

    @Size(max = 120, message = "Los apellidos no pueden superar los 120 caracteres.")
    @Pattern(regexp = ValidationConstants.REGEX_NAME, message = ValidationConstants.MSG_NAME_FORMAT)
    String apellidos,

    @Email(message = "El correo electrónico no es válido.")
    @Size(max = 120, message = "El email no puede tener más de 120 caracteres.")
    @Pattern(regexp = ValidationConstants.REGEX_NO_SPACES, message = ValidationConstants.MSG_NO_SPACES)
    String email,

    @Size(min = 3, max = 40, message = "El alias debe tener entre 3 y 40 caracteres.")
    String alias
) {}