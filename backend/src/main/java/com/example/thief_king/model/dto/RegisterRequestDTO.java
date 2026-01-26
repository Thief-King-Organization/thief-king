package com.example.thief_king.model.dto;

import jakarta.validation.constraints.*;

public record RegisterRequestDTO(
    @NotBlank 
    @Size(max = 60) 
    @Pattern(
        regexp = "^[\\p{L}]+(?:[ \\-'][\\p{L}]+)*$",
        message = "El nombre solo puede contener letras y separadores (espacio, guion o apóstrofe)."
    )
    String nombre, 

    @NotBlank 
    @Size(max = 120)
    @Pattern(
        regexp = "^[\\p{L}]+(?:[ \\-'][\\p{L}]+)*$",
        message = "Los apellidos solo pueden contener letras y separadores (espacio, guion o apóstrofe)."
    ) 
    String apellidos,

    @NotBlank 
    @Email(message = "El correo electrónico no es válido.")
    @Size(max = 120)
    @Pattern(regexp = "^[^\\s]+$", message = "El email no puede contener espacios.") 
    String email,

    @NotBlank 
    @Size(min = 8, max = 72)
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,72}$",
        message = "La contraseña debe tener mayúscula, minúscula, número y carácter especial."
    ) 
    String password,

    @NotBlank 
    @Size(min = 3, max = 40)
    @Pattern(
        regexp = "^[A-Za-z0-9_]+$",
        message = "El alias solo puede contener letras, números y guion bajo."
    ) 
    String alias
) {}