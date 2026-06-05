package com.example.thief_king.service.game.round;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

@Service
public class RoundSummaryService {

  private final GameStateManager gameStateManager;
  private final RoundService roundService;
  private final PlayerService playerService;
  private final ParticipacionService participacionService;

  public RoundSummaryService(GameStateManager gameStateManager, RoundService roundService, PlayerService playerService,
      ParticipacionService participacionService) {
    this.gameStateManager = gameStateManager;
    this.roundService = roundService;
    this.playerService = playerService;
    this.participacionService = participacionService;
  }

  @Transactional
  public void acknowledgeSummary(String email, Long gameId) {
    if (!participacionService.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    GameState gameState = gameStateManager.getGameState(gameId);

    Round currentRound = roundService.getCurrentRound(gameState);

    validateRoundIsInScoreSummary(currentRound);

    Player player = playerService.getByEmail(email);

    currentRound.getSummaryAcknowledgements().add(player.getId());

    if (haveAllPlayersAcknowledged(gameState, currentRound)) {
      roundService.advanceToNextRound(gameId);
    }
  }

  private void validateRoundIsInScoreSummary(Round currentRound) {
    if (currentRound.getRoundPhase() != RoundPhase.PUNTUACION) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La ronda no está en fase de puntuación");
    }
  }

  private boolean haveAllPlayersAcknowledged(GameState gameState, Round currentRound) {
    return currentRound.getSummaryAcknowledgements().size() >= gameState.getActivePlayerCount();
  }
}
