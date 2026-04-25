package com.example.thief_king.model.dto.game;

import java.util.Map;

public record BetUpdateEventDTO(
    Long gameId,
    Integer roundNumber,
    String phase,
    Integer currentTurn,
    Map<Integer, Integer> bets
) {}