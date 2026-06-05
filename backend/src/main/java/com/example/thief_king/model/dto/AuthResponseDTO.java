package com.example.thief_king.model.dto;

public record AuthResponseDTO(
        String token,
        ProfileResponseDTO user) {
}
