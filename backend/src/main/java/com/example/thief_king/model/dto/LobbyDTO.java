package com.example.thief_king.model.dto;

import com.example.thief_king.model.enums.ScoringMethod;
import java.util.List;

public record LobbyDTO(
    Long id,
    int maxJugadores,
    int numRondas,
    boolean esPrivada,
    String codigo,
    String estado,
    String anfitrion,
    ScoringMethod scoringMethod,
    List<PlayerInLobbyDTO> jugadores) {
}
