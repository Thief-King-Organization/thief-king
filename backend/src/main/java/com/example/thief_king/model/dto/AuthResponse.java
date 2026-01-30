package com.example.thief_king.model.dto;

public record AuthResponse(
        String token,
        ProfileResponse user) {
}
