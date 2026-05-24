package com.example.thief_king.model.dto.game.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatMessageRequestDTO(
        Long gameId,

        @NotBlank
        String alias,

        @NotBlank
        @Size(max = 255)
        String message
) {
}