package com.example.thief_king.model.dto.game;

import java.util.Map;

public record BetUpdateEventDTO(
    Long gameId,
    Integer roundNumber,
    String phase,
    Integer currentTurn,
    Integer lastPlayerIndex,
    Integer lastBetAmount,
    Map<Integer, Integer> bets
) {}