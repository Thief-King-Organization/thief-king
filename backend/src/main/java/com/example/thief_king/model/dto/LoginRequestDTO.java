package com.example.thief_king.model.dto;

import jakarta.validation.constraints.*;

public record LoginRequestDTO(
        @NotBlank(message = "El identificador no puede estar vacío.")
        @Size(max = 120, message = "El identificador no puede tener más de 120 caracteres.")
        String identificador,

        @NotBlank(message = "La contraseña no puede estar vacía.")
        @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.")
        String password) {
}