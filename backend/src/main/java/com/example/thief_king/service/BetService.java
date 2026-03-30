package com.example.thief_king.service;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.dto.game.BetDTO;
import com.example.thief_king.model.dto.game.BetUpdateEventDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.roundPhase;

import jakarta.transaction.Transactional;

@Service
public class BetService {

  private final GameService gameService;
  private final PlayerService playerService;
  private final GameStateManager gameStateManager;
  private final GameEventPublisher gameEventPublisher;

  public BetService(
    GameService gameService,
    PlayerService playerService,
    GameStateManager gameStateManager,
    GameEventPublisher gameEventPublisher
) {
  this.gameService = gameService;
  this.playerService = playerService;
  this.gameStateManager = gameStateManager;
  this.gameEventPublisher = gameEventPublisher;
}

  @Transactional
  public void makeBet(String email, Long gameId, BetDTO dto) {
    Game game = gameService.findById(gameId);
    validateGameInProgress(game);

    Player player = playerService.getByEmail(email);
    GameState gameState = gameStateManager.getGame(gameId);

    Round currentRound = getCurrentRoundOrThrow(gameState);
    validateRoundInBettingPhase(currentRound);

    Integer playerIndex = gameService.findPlayerIndex(gameState, player.getId());
    validatePlayerTurn(currentRound, playerIndex);

    initializeBetsIfNeeded(currentRound);
    validatePlayerHasNotBetYet(currentRound, playerIndex);

    int betAmount = dto.bet();
    int roundNumber = currentRound.getRoundNumber();
    int numPlayers = gameState.getPlayers().size();

    validateBetRange(betAmount, roundNumber);
    validateLastPlayerRestriction(currentRound, numPlayers, roundNumber, betAmount);

    saveBet(currentRound, playerIndex, betAmount);
    advanceRoundAfterBet(currentRound, numPlayers, playerIndex);

    publishBetUpdate(gameId, currentRound);
    publishRoundPhaseIfNeeded(gameId, currentRound);
  }

  private void validateGameInProgress(Game game) {
    if (game.getEstado() != GameStateEnum.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
  }

  private Round getCurrentRoundOrThrow(GameState gameState) {
    Round currentRound = gameState.getCurrentRound();

    if (currentRound == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene una ronda activa");
    }

    return currentRound;
  }

  private void validateRoundInBettingPhase(Round currentRound) {
    if (currentRound.getRoundPhase() != roundPhase.APUESTAS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La ronda no está en fase de apuestas");
    }
  }

  private void validatePlayerTurn(Round currentRound, Integer playerIndex) {
    if (!playerIndex.equals(currentRound.getTurn())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No es tu turno para apostar");
    }
  }

  private void initializeBetsIfNeeded(Round currentRound) {
    if (currentRound.getBets() == null) {
      currentRound.setBets(new HashMap<>());
    }
  }

  private void validatePlayerHasNotBetYet(Round currentRound, Integer playerIndex) {
    if (currentRound.getBets().containsKey(playerIndex)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya has realizado tu apuesta en esta ronda");
    }
  }

  private void validateBetRange(int betAmount, int roundNumber) {
    if (betAmount < 0 || betAmount > roundNumber) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "La apuesta debe estar entre 0 y " + roundNumber
      );
    }
  }

  private void validateLastPlayerRestriction(Round currentRound, int numPlayers, int roundNumber, int betAmount) {
    if (!gameStateManager.isLastPlayerToBet(currentRound, numPlayers)) {
      return;
    }

    int previousBetsTotal = gameStateManager.getPreviousBetsTotal(currentRound);
    int forbiddenBet = roundNumber - previousBetsTotal;

    if (betAmount == forbiddenBet) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "No puedes realizar esa apuesta porque la suma total de apuestas coincidiría con las bazas que se juegan en la ronda"
      );
    }
  }

  private void saveBet(Round currentRound, Integer playerIndex, int betAmount) {
    currentRound.getBets().put(playerIndex, betAmount);
  }

  private void advanceRoundAfterBet(Round currentRound, int numPlayers, Integer playerIndex) {
    if (gameStateManager.areAllBetsDone(currentRound, numPlayers)) {
      currentRound.setRoundPhase(roundPhase.JUEGO);
      currentRound.setTurn(currentRound.getLeader());
      return;
    }

    Integer nextPlayer = gameStateManager.nextPlayerWithoutBet(currentRound, numPlayers, playerIndex);
    currentRound.setTurn(nextPlayer);
  }

  private void publishBetUpdate(Long gameId, Round currentRound) {
    gameEventPublisher.betUpdate(
        new BetUpdateEventDTO(
            gameId,
            currentRound.getRoundNumber(),
            currentRound.getRoundPhase().name(),
            currentRound.getTurn(),
            Map.copyOf(currentRound.getBets())
        )
    );
  }

  private void publishRoundPhaseIfNeeded(Long gameId, Round currentRound) {
    if (currentRound.getRoundPhase() == roundPhase.JUEGO) {
      gameEventPublisher.roundPhase(
          gameId,
          currentRound.getRoundNumber(),
          currentRound.getRoundPhase().name()
      );
    }
  }
}