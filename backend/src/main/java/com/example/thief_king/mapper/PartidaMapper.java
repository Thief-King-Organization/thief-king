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
public class PartidaMapper {

    public PublicGameDTO toPublicGameDTO(Game partida) {
        if (partida == null) return null;
        return new PublicGameDTO(
            partida.getId(),
            partida.getMaxJugadores(),
            partida.getNumRondas(),
            partida.getParticipations().size(),
            partida.getAnfitrion().getAlias(),
            partida.getScoringMethod() != null ? partida.getScoringMethod() : ScoringMethod.CLASSIC
          );
    }

    public PublicGameDTO toPublicGameDTO(Game partida, int jugadoresActuales) {
        if (partida == null) return null;
        return new PublicGameDTO(
            partida.getId(),
            partida.getMaxJugadores(),
            partida.getNumRondas(),
            jugadoresActuales,
            partida.getAnfitrion().getAlias(),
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
            partida.getMaxJugadores(),
            partida.getNumRondas(),
            Boolean.TRUE.equals(partida.getEsPrivada()),
            partida.getCodigo(),
            partida.getEstado().name(),
            partida.getAnfitrion().getAlias(),
            partida.getScoringMethod(),
            players);
    }
}
