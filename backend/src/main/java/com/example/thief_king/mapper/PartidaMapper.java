package com.example.thief_king.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PlayerInLobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.partida.Partida;

@Component
public class PartidaMapper {

    public PublicGameDTO toPublicGameDTO(Partida partida) {
        if (partida == null) return null;
        return new PublicGameDTO(
            partida.getId(),
            partida.getMaxJugadores(),
            partida.getParticipaciones().size(),
            partida.getAnfitrion().getAlias()
          );
    }

    public PublicGameDTO toPublicGameDTO(Partida partida, int jugadoresActuales) {
        if (partida == null) return null;
        return new PublicGameDTO(
            partida.getId(),
            partida.getMaxJugadores(),
            jugadoresActuales,
            partida.getAnfitrion().getAlias());
    }

    public PlayerInLobbyDTO toPlayerInLobbyDTO(Participacion participacion) {
        if (participacion == null) return null;
        return new PlayerInLobbyDTO(
            participacion.getJugador().getAlias(),
            Boolean.TRUE.equals(participacion.getEsAnfitrion()));
    }

    public LobbyDTO toLobbyDTO(Partida partida, List<Participacion> participaciones) {
        if (partida == null) return null;
        List<PlayerInLobbyDTO> players = participaciones.stream()
            .map(this::toPlayerInLobbyDTO)
            .toList();
        return new LobbyDTO(
            partida.getId(),
            partida.getMaxJugadores(),
            Boolean.TRUE.equals(partida.getEsPrivada()),
            partida.getCodigo(),
            partida.getEstado().name(),
            partida.getAnfitrion().getAlias(),
            players);
    }
}
