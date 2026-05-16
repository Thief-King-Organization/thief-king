package com.example.thief_king.model.dto.game;

import java.util.List;

public record TableStateDTO(
    Long gameId,
    Integer ronda,
    String faseRonda,
    Integer bazaActual,
    Integer turnoJugadorIndex,
    Integer liderJugadorIndex,
    List<PlayerTableStateDTO> jugadores,
    List<CardDTO> miMano,
    CardDTO winningCard,
    String winningPlayerAlias,
    Integer winningPlayerIndex,
    List<RoundScoreDTO> roundResults,
    CardDTO lastPlayedCard,
    String lastPlayedPlayerAlias,
    Integer lastPlayedPlayerIndex
) {}
