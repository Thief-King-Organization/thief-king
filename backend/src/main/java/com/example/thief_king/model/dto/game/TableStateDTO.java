package com.example.thief_king.model.dto.game;

import java.util.List;

public record TableStateDTO(
    Long gameId,
    Integer round,
    String roundPhase,
    Integer currentTrick,
    Integer playerTurnIndex,
    Integer playerLeaderIndex,
    List<PlayerTableStateDTO> players,
    List<CardDTO> myHand,
    CardDTO winningCard,
    String winningPlayerAlias,
    Integer winningPlayerIndex,
    List<RoundScoreDTO> roundResults
) {}
