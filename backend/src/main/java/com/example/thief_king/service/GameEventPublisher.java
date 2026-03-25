package com.example.thief_king.service;

import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.RoundEventDTO;

import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class GameEventPublisher {

  private final SimpMessagingTemplate messaging;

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

  public void roundPhase(Long gameId, Integer ronda, String fase) {
    RoundEventDTO payload = new RoundEventDTO(gameId, ronda, fase);
    messaging.convertAndSend("/topic/game/" + gameId + "/round", payload);
  }
}
