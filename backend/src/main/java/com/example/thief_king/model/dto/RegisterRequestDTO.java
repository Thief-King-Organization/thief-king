package com.example.thief_king.model.dto;

import jakarta.validation.constraints.*;

public record RegisterRequestDTO(
    @NotBlank @Size(max = 60) String nombre, 
    @NotBlank @Size(max = 120) String apellidos,
    @NotBlank @Email @Size(max = 120) String email,
    @NotBlank @Size(min = 8, max = 72) String password,
    @NotBlank @Size(min = 3, max = 40) String alias
) {}