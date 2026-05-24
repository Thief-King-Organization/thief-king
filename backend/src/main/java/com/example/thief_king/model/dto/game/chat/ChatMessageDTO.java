package com.example.thief_king.model.dto.game.chat;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ChatMessageDTO(
    Long gameId,
    String alias,
    String message,
    LocalDateTime timestamp
) {}
