package com.example.thief_king.model.dto;

import java.util.List;

public record LobbyDTO(
    Long id,
    int maxPlayers,
    boolean isPrivate,
    String code,
    String state,
    String host,
    List<PlayerInLobbyDTO> players) {
}
