package com.example.thief_king.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PlayerInLobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.enums.ScoringMethod;

@Component
public class GameMapper {

    public PublicGameDTO toPublicGameDTO(Game partida) {
        if (partida == null) return null;
        return new PublicGameDTO(
            partida.getId(),
            partida.getMaxPlayers(),
            partida.getParticipations().size(),
            partida.getHost().getAlias(),
            partida.getScoringMethod() != null ? partida.getScoringMethod() : ScoringMethod.CLASSIC
          );
    }

    public PublicGameDTO toPublicGameDTO(Game partida, int jugadoresActuales) {
        if (partida == null) return null;
        return new PublicGameDTO(
            partida.getId(),
            partida.getMaxPlayers(),
            jugadoresActuales,
            partida.getHost().getAlias(),
            partida.getScoringMethod() != null ? partida.getScoringMethod() : ScoringMethod.CLASSIC);
    }

    public PlayerInLobbyDTO toPlayerInLobbyDTO(Participation participacion) {
        if (participacion == null) return null;
        return new PlayerInLobbyDTO(
            participacion.getPlayer().getAlias(),
            Boolean.TRUE.equals(participacion.getIsHost()));
    }

    public LobbyDTO toLobbyDTO(Game partida, List<Participation> participaciones) {
        if (partida == null) return null;
        List<PlayerInLobbyDTO> players = participaciones.stream()
            .map(this::toPlayerInLobbyDTO)
            .toList();
        return new LobbyDTO(
            partida.getId(),
            partida.getMaxPlayers(),
            Boolean.TRUE.equals(partida.getIsPrivate()),
            partida.getCode(),
            partida.getState().name(),
            partida.getHost().getAlias(),
            players);
    }
}
