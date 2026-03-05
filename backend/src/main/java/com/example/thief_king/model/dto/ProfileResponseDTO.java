package com.example.thief_king.model.dto;

public record ProfileResponseDTO(
        Integer id,
        String nombre,
        String apellidos,
        String email,
        String alias) {
}
