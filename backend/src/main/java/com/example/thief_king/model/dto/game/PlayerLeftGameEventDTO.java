package com.example.thief_king.model.dto.game;

public record PlayerLeftGameEventDTO(
    Long gameId,
    Integer playerId,
    String alias,
    Integer playerIndex,
    int activePlayerCount
) {}
