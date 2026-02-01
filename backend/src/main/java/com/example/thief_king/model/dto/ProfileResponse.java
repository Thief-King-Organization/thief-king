package com.example.thief_king.model.dto;

public record ProfileResponse(
        Integer id,
        String nombre,
        String apellidos,
        String email,
        String alias) {
}
