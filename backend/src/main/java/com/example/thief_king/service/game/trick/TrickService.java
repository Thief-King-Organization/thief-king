package com.example.thief_king.service.game.trick;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.round.RoundService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;
import com.example.thief_king.service.game.ranking.RankingService;
import com.example.thief_king.service.game.score.ScoreService;

@Service
public class TrickService {
  
  private static final long TRICK_RESULT_DELAY = 1800;

  private final ScoreService scoreService;
  private final GameEventPublisher gameEventPublisher;
  private final Map<String, GameRulesInterface> strategies;
  private final RoundService roundService;
  private final TaskScheduler taskScheduler;
  private final CardRulesHelper cardRulesHelper;
  private final RankingService rankingService;
  private final GameStateManager gameStateManager;

  public TrickService(ScoreService scoreService, GameEventPublisher gameEventPublisher, 
    Map<String, GameRulesInterface> strategies, RoundService roundService, TaskScheduler taskScheduler,
    CardRulesHelper cardRulesHelper, RankingService rankingService, GameStateManager gameStateManager) {
      this.scoreService = scoreService;
      this.gameEventPublisher = gameEventPublisher;
      this.strategies = strategies;
      this.roundService = roundService;
      this.taskScheduler = taskScheduler;
      this.cardRulesHelper = cardRulesHelper;
      this.rankingService = rankingService;
      this.gameStateManager = gameStateManager;
  }
   
  public Trick getCurrentTrick(Round currentRound) {
    Trick currentTrick = currentRound.getCurrentTrick();

    if (currentTrick == null) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "La ronda no tiene una baza activa"
      );
    }

    return currentTrick;
  }

  public void validatePlayerHasNotPlayedInCurrentTrick(Trick currentTrick, Integer playerIndex) {
    boolean alreadyPlayed = currentTrick.getPlays()
        .stream()
        .anyMatch(play -> play.getPlayerIndex().equals(playerIndex));

    if (alreadyPlayed) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "El jugador ya ha jugado una carta en esta baza"
      );
    }
  }

  public boolean isTrickComplete(Trick currentTrick, GameState gameState) {
    return currentTrick.getPlays().size() == gameState.getActivePlayerCount();
  }

  public void finishTrick(Round currentRound, Trick currentTrick, GameState gameState, Long gameId, Game game) {
    GameRulesInterface rules = getRulesForGame(game);
    Play winningPlay = rules.determineTrickWinner(currentTrick);
    Integer winnerIndex = winningPlay != null ? winningPlay.getPlayerIndex() : null;

    if (winnerIndex != null) {
      incrementTricksWon(currentRound, winnerIndex);
    }

    currentTrick.setIsClosed(true);
    addCompletedTrick(currentRound, currentTrick);

    Integer whiteGlovePlayerIndex = cardRulesHelper.findWhiteGlovePlayerIndex(currentTrick);
    Integer nextLeader = winnerIndex != null ? winnerIndex 
      : findNextLeaderWhenTrickIsCancelled(rules, currentRound, currentTrick);

    currentRound.setLeader(nextLeader);
    currentRound.setTurn(null);

    boolean lastTrickOfRound = currentTrick.getTurn() >= currentRound.getRoundNumber();

    if (lastTrickOfRound) {
      currentRound.setRoundPhase(RoundPhase.PUNTUACION);

      List<RoundScoreDTO> roundScores = scoreService.calculateAllPlayersRoundPoints(gameState, game, currentRound);

      rankingService.saveRoundResults(game, gameState, currentRound, roundScores);

      gameEventPublisher.roundScore(gameId, roundScores);
      gameStateManager.applyRoundScores(gameId, roundScores);
      roundService.scheduleAutomaticAdvanceToNextRound(gameId, currentRound.getRoundNumber());

      return;
    }

    taskScheduler.schedule(
        () -> {
          currentRound.setTurn(nextLeader);

          currentRound.setCurrentTrick(
              Trick.builder()
                  .leader(nextLeader)
                  .turn(currentTrick.getTurn() + 1)
                  .isClosed(false)
                  .plays(new ArrayList<>())
                  .build()
          );

          gameEventPublisher.publishTableStateChanged(gameId);
        },
        Instant.now().plusMillis(TRICK_RESULT_DELAY)
    );
  }

  public void incrementTricksWon(Round currentRound, Integer winnerIndex) {
    if (currentRound.getWonTricks() == null) {
        currentRound.setWonTricks(new HashMap<>());
    }

    Integer currentWins = currentRound.getWonTricks().getOrDefault(winnerIndex, 0);
        currentRound.getWonTricks().put(winnerIndex, currentWins + 1);
  }

  public void addCompletedTrick(Round currentRound, Trick trick) {
    if (currentRound.getCompletedTricks() == null) {
      currentRound.setCompletedTricks(new ArrayList<>());
    }
    currentRound.getCompletedTricks().add(trick);
  }

  private GameRulesInterface getRulesForGame(Game game) {
    if (game == null || game.getScoringMethod() == null) {
      throw new IllegalStateException("Game or scoringMethod cannot be null");
    }

    String strategyKey = game.getScoringMethod().name().toLowerCase() + "Rules";
    GameRulesInterface rules = strategies.get(strategyKey);

    if (rules == null) {
      throw new IllegalStateException("No scoring strategy found for: " + game.getScoringMethod());
    }

    return rules;
  }

  private Integer findNextLeaderWhenTrickIsCancelled(GameRulesInterface gameRules, Round currentRound, Trick currentTrick) {
    Play lastEffectPlay = findLastEffectPlay(currentTrick);

    if (lastEffectPlay == null) {
      return currentRound.getLeader();
    }

    if (cardRulesHelper.isWhiteGlove(lastEffectPlay.getPlayedCard())) {
      return lastEffectPlay.getPlayerIndex();
    }

    if (cardRulesHelper.isPolice(lastEffectPlay.getPlayedCard())) {
      Play theoreticalWinner = gameRules.determineTrickWinnerIgnoringPolice(currentTrick);

      return theoreticalWinner != null
          ? theoreticalWinner.getPlayerIndex()
          : lastEffectPlay.getPlayerIndex();
    }

    return currentRound.getLeader();
  }

  private Play findLastEffectPlay(Trick trick) {
    return trick.getPlays().stream()
        .filter(play ->
            cardRulesHelper.isWhiteGlove(play.getPlayedCard())
                || cardRulesHelper.isPolice(play.getPlayedCard())
        )
        .reduce((current, possible) ->
            possible.getOrder() > current.getOrder()
                ? possible
                : current
        )
        .orElse(null);
  }
}
