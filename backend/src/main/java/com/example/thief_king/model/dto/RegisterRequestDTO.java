package com.example.thief_king.model.dto;

import jakarta.validation.constraints.*;

public record RegisterRequestDTO(
        @NotBlank(message = "El nombre no puede estar vacío.") @Size(max = 60, message = "El nombre no puede tener más de 60 caracteres.") @Pattern(regexp = "^[\\p{L}]++(?:[ \\-'][\\p{L}]++)*+$", message = "El nombre solo puede contener letras y separadores (espacio, guion o apóstrofe).") String nombre,

        @NotBlank(message = "Los apellidos no pueden estar vacíos.") @Size(max = 120, message = "Los apellidos no pueden tener más de 120 caracteres.") @Pattern(regexp = "^[\\p{L}]++(?:[ \\-'][\\p{L}]++)*+$", message = "Los apellidos solo pueden contener letras y separadores (espacio, guion o apóstrofe).") String apellidos,

        @NotBlank(message = "El email no puede estar vacío.") @Email(message = "El correo electrónico no es válido.") @Size(max = 120, message = "El email no puede tener más de 120 caracteres.") @Pattern(regexp = "^[^\\s]+$", message = "El email no puede contener espacios.") String email,

        @NotBlank(message = "La contraseña no puede estar vacía.") @Size(min = 8, max = 72, message = "La contraseña debe tener entre 8 y 72 caracteres.") @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$", message = "La contraseña debe tener mayúscula, minúscula, número y carácter especial.") String password,

        @NotBlank(message = "El alias no puede estar vacío.") @Size(min = 3, max = 40, message = "El alias debe tener entre 3 y 40 caracteres.") @Pattern(regexp = "^\\w+$", message = "El alias solo puede contener letras, números y guion bajo.") String alias) {
}