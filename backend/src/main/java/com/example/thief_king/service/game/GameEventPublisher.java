package com.example.thief_king.service.game;

import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.BetUpdateEventDTO;
import com.example.thief_king.model.dto.game.PlayerLeftGameEventDTO;
import com.example.thief_king.model.dto.game.RoundEventDTO;
import com.example.thief_king.model.dto.game.RoundScoreDTO;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class GameEventPublisher {

  private final SimpMessagingTemplate messaging;
  private static final String GAME_TOPIC_PREFIX = "/topic/game/";

  public GameEventPublisher(SimpMessagingTemplate messaging) {
    this.messaging = messaging;
  }

  public void created(PublicGameDTO game) {
    messaging.convertAndSend("/topic/public-games/created", game);
  }

  public void playerJoined(PublicGameDTO game) {
    messaging.convertAndSend("/topic/public-games/updated", game);
  }

  public void playerLeft(PublicGameDTO game) {
    messaging.convertAndSend("/topic/public-games/updated", game);
  }

  public void gameRemoved(Long gameId) {
    Object payload = Map.of("id", gameId);
    messaging.convertAndSend("/topic/public-games/removed", payload);
  }

  public void lobbyUpdated(Long gameId, LobbyDTO lobby) {
    messaging.convertAndSend("/topic/lobby/" + gameId, lobby);
  }

  public void gameStarted(Long gameId) {
    Object payload = Map.of("gameId", gameId);
    messaging.convertAndSend("/topic/lobby/" + gameId + "/started", payload);
  }


  public void playerLeftGame(PlayerLeftGameEventDTO event) {
    messaging.convertAndSend(GAME_TOPIC_PREFIX + event.gameId() + "/player-left", (Object) Map.of(
        "type", "PLAYER_LEFT_GAME",
        "gameId", event.gameId(),
        "playerId", event.playerId(),
        "alias", event.alias(),
        "playerIndex", event.playerIndex(),
        "activePlayerCount", event.activePlayerCount()
    ));
  }

  public void roundPhase(Long gameId, Integer roundNumber, String phase) {
    RoundEventDTO payload = new RoundEventDTO(gameId, roundNumber, phase);
    messaging.convertAndSend(GAME_TOPIC_PREFIX + gameId + "/round", payload);
  }

  public void betUpdate(BetUpdateEventDTO event) {
    messaging.convertAndSend(GAME_TOPIC_PREFIX + event.gameId() + "/bets", event);
  }

  public void publishTableStateChanged(Long gameId) {
    Object payload = Map.of("gameId", gameId);
    messaging.convertAndSend("/topic/table/" + gameId, payload);
  }

  public void roundScore(Long gameId, List<RoundScoreDTO> scores) {
    messaging.convertAndSend(GAME_TOPIC_PREFIX + gameId + "/score", scores);
  }
}
