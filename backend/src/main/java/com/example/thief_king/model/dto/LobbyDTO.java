package com.example.thief_king.model.dto;

import java.util.List;

public record LobbyDTO(
    Long id,
    int maxJugadores,
    boolean esPrivada,
    String codigo,
    String estado,
    String anfitrion,
    List<PlayerInLobbyDTO> jugadores) {
}
