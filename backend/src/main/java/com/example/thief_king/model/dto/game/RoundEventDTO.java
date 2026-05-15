package com.example.thief_king.model.dto.game;

public record RoundEventDTO(
  Long gameId,
  Integer round,
  String phase
) {}
