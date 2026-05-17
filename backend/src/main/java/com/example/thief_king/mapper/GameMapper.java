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

    public PublicGameDTO toPublicGameDTO(Game game) {
        if (game == null) return null;
        return new PublicGameDTO(
            game.getId(),
            game.getMaxPlayers(),
            game.getParticipations().size(),
            game.getHost().getAlias(),
            game.getScoringMethod() != null ? game.getScoringMethod() : ScoringMethod.CLASSIC
          );
    }

    public PublicGameDTO toPublicGameDTO(Game game, int currentPlayers) {
        if (game == null) return null;
        return new PublicGameDTO(
            game.getId(),
            game.getMaxPlayers(),
            currentPlayers,
            game.getHost().getAlias(),
            game.getScoringMethod() != null ? game.getScoringMethod() : ScoringMethod.CLASSIC);
    }

    public PlayerInLobbyDTO toPlayerInLobbyDTO(Participation participation) {
        if (participation == null) return null;
        return new PlayerInLobbyDTO(
            participation.getPlayer().getAlias(),
            Boolean.TRUE.equals(participation.getIsHost()));
    }

    public LobbyDTO toLobbyDTO(Game game, List<Participation> participations) {
        if (game == null) return null;
        List<PlayerInLobbyDTO> players = participations.stream()
            .map(this::toPlayerInLobbyDTO)
            .toList();
        return new LobbyDTO(
            game.getId(),
            game.getMaxPlayers(),
            Boolean.TRUE.equals(game.getIsPrivate()),
            game.getCode(),
            game.getState().name(),
            game.getHost().getAlias(),
            players);
    }
}
