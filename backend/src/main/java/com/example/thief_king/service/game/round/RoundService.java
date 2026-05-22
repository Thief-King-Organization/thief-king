package com.example.thief_king.service.game.round;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.TaskScheduler;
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

  private static final int MAX_ROUNDS = 10;
  private final GameStateManager gameStateManager;
  private final RoundFactory roundFactory;
  private final ScoreService scoreService;
  private final GameEventPublisher gameEventPublisher;
  private final TaskScheduler roundEventsScheduler;
  private final GameRepository gameRepository;
  private final RankingService rankingService;

  public RoundService(GameStateManager gameStateManager, RoundFactory roundFactory, ScoreService scoreService,
    GameEventPublisher gameEventPublisher, TaskScheduler roundEventsScheduler, GameRepository gameRepository,
    RankingService rankingService) {
      this.gameStateManager = gameStateManager;
      this.roundFactory = roundFactory;
      this.scoreService = scoreService;
      this.gameEventPublisher = gameEventPublisher;
      this.roundEventsScheduler = roundEventsScheduler;
      this.gameRepository = gameRepository;
      this.rankingService = rankingService;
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

    List<RoundScoreDTO> roundScores = calculateAndApplyScores(game, gameState, currentRound);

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

  private List<RoundScoreDTO> calculateAndApplyScores(Game game, GameState gameState, Round currentRound) {
    
    List<RoundScoreDTO> roundScores = scoreService.calculateAllPlayersRoundPoints(gameState, game, currentRound);

    rankingService.saveRoundResults(game, gameState, currentRound, roundScores);
    gameStateManager.applyRoundScores(game.getId(), roundScores);

    return roundScores;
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
          gameEventPublisher.roundPhase(gameId, roundNumber, "DEALT");
          gameEventPublisher.publishTableStateChanged(gameId);
        },
        Instant.now().plusMillis(1000)
    );

    roundEventsScheduler.schedule(
        () -> {
          nextRound.setRoundPhase(RoundPhase.APUESTAS);
          nextRound.setTurn(nextRound.getLeader());

          gameEventPublisher.roundPhase(gameId, roundNumber, "BETS");
          gameEventPublisher.publishTableStateChanged(gameId);
        },
        Instant.now().plusMillis(2500)
    );
  }

  public void scheduleAutomaticAdvanceToNextRound(Long gameId, Integer roundNumber) {
    roundEventsScheduler.schedule(
        () -> advanceToNextRoundIfStillInScoreSummary(gameId, roundNumber),
        Instant.now().plusSeconds(30)
    );
  }

  @Transactional
  public void advanceToNextRoundIfStillInScoreSummary(Long gameId, Integer expectedRoundNumber) {
    GameState gameState = gameStateManager.getGameState(gameId);
    Round currentRound = getCurrentRound(gameState);

    if (!currentRound.getRoundNumber().equals(expectedRoundNumber)) {
      return;
    }

    if (currentRound.getRoundPhase() != RoundPhase.PUNTUACION) {
      return;
    }

    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.NOT_FOUND,
            "Partida no encontrada"
        ));

    advanceToNextRound(game);
  }
}