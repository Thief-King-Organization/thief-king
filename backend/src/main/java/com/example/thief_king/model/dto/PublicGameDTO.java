package com.example.thief_king.model.dto;

import com.example.thief_king.model.enums.ScoringMethod;

public record PublicGameDTO(
  Long id,
  Integer maxPlayers,
  Integer currentPlayers,
  String host,
  ScoringMethod scoringMethod
) {

  public PublicGameDTO(Long id, Integer maxJugadores, Integer jugadoresActuales, String anfitrion) {
    this(id, maxJugadores, jugadoresActuales, anfitrion, ScoringMethod.CLASSIC);
  }
}
