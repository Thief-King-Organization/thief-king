package com.example.thief_king.service.game.round;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Deck;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.ranking.RankingService;
import com.example.thief_king.service.game.score.ScoreService;


@Service
public class RoundService {

  private static final Logger log = LoggerFactory.getLogger(RoundService.class);
  private static final int MAX_ROUNDS = 2;
  private final GameStateManager gameStateManager;
  private final RoundFactory roundFactory;
  private final GameEventPublisher gameEventPublisher;
  private final ScheduledExecutorService roundEventsScheduler;
  private final GameRepository gameRepository;

  @Autowired
  public RoundService(GameStateManager gameStateManager, RoundFactory roundFactory, GameEventPublisher gameEventPublisher, 
    GameRepository gameRepository) {
      this(gameStateManager, roundFactory, gameEventPublisher, Executors.newSingleThreadScheduledExecutor(), gameRepository);
  }

  // Public for testing (cross-package access)
  public RoundService(GameStateManager gameStateManager, RoundFactory roundFactory, GameEventPublisher gameEventPublisher, 
    ScheduledExecutorService roundEventsScheduler, GameRepository gameRepository) {
      this.gameStateManager = gameStateManager;
      this.roundFactory = roundFactory;
      this.gameEventPublisher = gameEventPublisher;
      this.roundEventsScheduler = roundEventsScheduler;
      this.gameRepository = gameRepository;
  }

  @Transactional
  public void advanceToNextRound(Long gameId) {
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Partida no encontrada"
        ));

    advanceToNextRound(game);
  }

  @Transactional
  public void advanceToNextRound(Game game) {
    Long gameId = game.getId();
    GameState gameState = gameStateManager.getGameState(gameId);
    Round currentRound = getCurrentRound(gameState);

    validateCanAdvanceToNextRound(game, currentRound);

    if (currentRound.getRoundNumber() >= MAX_ROUNDS) {
      gameStateManager.finishGame(game, gameState);
      gameEventPublisher.roundPhase(game.getId(), gameState.getCurrentRound().getRoundNumber(), "GAME_FINISHED");
      return;
    }
    Round nextRound = createNextRound(gameState, currentRound);

    updateGameState(gameId, nextRound);
    updatePersistentGame(game, nextRound);

    publishNextRound(gameId, nextRound);
  }

  public Round getCurrentRound(GameState gameState) {
    Round currentRound = gameState.getCurrentRound();

    if (currentRound == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No existe ronda activa");
    }

    return currentRound;
  }

  private void validateCanAdvanceToNextRound(Game game, Round currentRound) {
    if (game.getEstado() != GameStateEnum.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }

    if (currentRound.getRoundPhase() != RoundPhase.PUNTUACION) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La ronda todavía no está en fase de puntuación");
    }
  }

  private Round createNextRound(GameState gameState, Round currentRound) {
    Integer nextRoundNumber = currentRound.getRoundNumber() + 1;

    Deck newDeck = Deck.crearMazoCompleto(gameState.getCardTypes());
    gameState.setDeck(newDeck);

    Round nextRound = roundFactory.createRound(
        nextRoundNumber,
        gameState.getPlayers().size(),
        newDeck
    );

    // Leader rotation: skip inactive players so the same player never leads twice in a row
    int activeCount = gameState.getActivePlayerCount();
    int activeLeaderIndex = (nextRoundNumber - 1) % activeCount;
    nextRound.setLeader(gameState.getNthActivePlayer(activeLeaderIndex));

    for (Hand hand : nextRound.getHands()) {
      if (gameState.getInactivePlayerIds().contains(hand.getPlayerIndex())) {
        hand.getCards().clear();
      }
    }

    return nextRound;
  }

  private void updateGameState(Long gameId, Round nextRound) {
    gameStateManager.replaceCurrentRound(gameId, nextRound);
  }

  private void updatePersistentGame(Game game, Round nextRound) {
    game.setRondaActual(nextRound.getRoundNumber());
    game.setTurnoActual(nextRound.getLeader());

    gameRepository.save(game);
  }

  private void publishNextRound(Long gameId, Round nextRound) {
    Integer roundNumber = nextRound.getRoundNumber();

    nextRound.setRoundPhase(RoundPhase.REPARTO);
    nextRound.setTurn(null);

    gameEventPublisher.publishTableStateChanged(gameId);

    gameEventPublisher.roundPhase(gameId, roundNumber, "SHUFFLING");

    roundEventsScheduler.schedule(
        () -> {
          try {
            gameEventPublisher.roundPhase(gameId, roundNumber, "DEALT");
            gameEventPublisher.publishTableStateChanged(gameId);
          } catch (Exception e) {
            log.error("Error publishing DEALT event for game {}: {}", gameId, e.getMessage(), e);
          }
        },
        1,
        TimeUnit.SECONDS
    );

    roundEventsScheduler.schedule(
        () -> {
          try {
            nextRound.setRoundPhase(RoundPhase.APUESTAS);
            nextRound.setTurn(nextRound.getLeader());

            gameEventPublisher.roundPhase(gameId, roundNumber, "BETS");
            gameEventPublisher.publishTableStateChanged(gameId);
          } catch (Exception e) {
            log.error("Error publishing BETS event for game {}: {}", gameId, e.getMessage(), e);
          }
        },
        2500,
        TimeUnit.MILLISECONDS
    );
  }

  public void scheduleAutomaticAdvanceToNextRound(Long gameId, Integer roundNumber) {
    roundEventsScheduler.schedule(
        () -> {
          try {
            advanceToNextRoundIfStillInScoreSummary(gameId, roundNumber);
          } catch (Exception e) {
            log.error("Error in automatic round advance for game {}: {}", gameId, e.getMessage(), e);
          }
        },
        30,
        TimeUnit.SECONDS
    );
  }

  @Transactional
  public void advanceToNextRoundIfStillInScoreSummary(Long gameId, Integer expectedRoundNumber) {
    GameState gameState;

    try {
      gameState = gameStateManager.getGameState(gameId);
    } catch (ResponseStatusException ex) {
      return;
    }

    Round currentRound = gameState.getCurrentRound();

    if (currentRound == null) {
      return;
    }

    if (!currentRound.getRoundNumber().equals(expectedRoundNumber)) {
      return;
    }

    if (currentRound.getRoundPhase() != RoundPhase.PUNTUACION) {
      return;
    }

    Game game = gameRepository.findById(gameId)
        .orElse(null);

    if (game == null || game.getEstado() != GameStateEnum.EN_CURSO) {
      return;
    }

    advanceToNextRound(game);
  }
}