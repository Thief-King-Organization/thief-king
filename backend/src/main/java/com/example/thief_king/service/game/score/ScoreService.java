package com.example.thief_king.service.game.score;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class ScoreService {

  private final Map<String, GameRulesInterface> strategies;

  public ScoreService(Map<String, GameRulesInterface> strategies) {
      this.strategies = strategies;
  }

  public List<RoundScoreDTO> calculateAllPlayersRoundPoints(GameState gameState, Game game, Round round) {
    List<PlayerOnGame> players = gameState.getPlayers();
    Map<Integer, Integer> bets = round.getBets();
    Map<Integer, Integer> wonTricksMap = round.getWonTricks();

    if (players == null || bets == null || wonTricksMap == null) {
      return new ArrayList<>();
    }

    List<RoundScoreDTO> provisionalResults = buildRoundScores(gameState, game, round);

    if (provisionalResults.isEmpty()) {
      return provisionalResults;
    }

    return markRoundWinners(provisionalResults);
  }

  private List<RoundScoreDTO> buildRoundScores(GameState gameState, Game game, Round round) {
    List<PlayerOnGame> players = gameState.getPlayers();
    Map<Integer, Integer> bets = round.getBets();
    Map<Integer, Integer> wonTricksMap = round.getWonTricks();
    List<Trick> completedTricks = round.getCompletedTricks() != null ? round.getCompletedTricks() : List.of();
    Set<Integer> inactivePlayerIds = gameState.getInactivePlayerIds();

    List<RoundScoreDTO> results = new ArrayList<>();

    for (int i = 0; i < players.size(); i++) {
      if (inactivePlayerIds.contains(i)) {
        continue;
      }

      RoundScoreDTO score = buildPlayerRoundScore(
          players.get(i),
          i,
          bets,
          wonTricksMap,
          completedTricks,
          game,
          round
      );

      results.add(score);
    }

    return results;
  }

  private RoundScoreDTO buildPlayerRoundScore(PlayerOnGame player, Integer playerIndex, Map<Integer, Integer> bets,
      Map<Integer, Integer> wonTricksMap, List<Trick> completedTricks, Game game, Round round) {
    
    Integer bet = bets.get(playerIndex);
    if (bet == null) {
      return new RoundScoreDTO(
          player.alias(),
          0,                          // bet=0
          0,                          // wonTricks=0
          0,                          // roundBasePoints=0
          0,                          // trickBonusPoints=0
          0,                          // roundTotalPoints=0
          player.puntosTotales() != null ? player.puntosTotales() : 0,
          false,                      // isWinner=false
          false                       // leftGame=false
      );
    }

    Integer wonTricks = wonTricksMap.getOrDefault(playerIndex, 0);
    Integer baseRoundPoints = calculateRoundPoints(game, bet, wonTricks, round.getRoundNumber());
    GameRulesInterface rules = getRulesForGame(game);
    double multiplier = rules.getAccuracyMultiplier(bet, wonTricks);
    Integer rawBonus = calculateTrickBonusForPlayer(game, playerIndex, completedTricks);
    Integer trickBonus = (int)(rawBonus * multiplier);
    Integer roundPoints = baseRoundPoints + trickBonus;
    Integer accumulatedScore =
        (player.puntosTotales() != null ? player.puntosTotales() : 0)
        + roundPoints;

    return new RoundScoreDTO(
        player.alias(),
        bet,
        wonTricks,
        baseRoundPoints,
        trickBonus,
        roundPoints,
        accumulatedScore,
        false,
        false // leftGame=false: only active players reach this point; inactive players are skipped above
    );
  }

  private List<RoundScoreDTO> markRoundWinners(List<RoundScoreDTO> scores) {
    Integer maxRoundTotalPoints = scores.stream()
        .map(RoundScoreDTO::roundTotalPoints)
        .max(Integer::compareTo)
        .orElse(0);

    boolean hasPositiveWinner = maxRoundTotalPoints > 0;

    return scores.stream()
        .map(score -> new RoundScoreDTO(
            score.alias(),
            score.bet(),
            score.wonTricks(),
            score.roundBasePoints(),
            score.trickBonusPoints(),
            score.roundTotalPoints(),
            score.accumulatedScore(),
            hasPositiveWinner && score.roundTotalPoints().equals(maxRoundTotalPoints),
            score.leftGame()
        ))
        .toList();
  }

  private Integer calculateTrickBonusForPlayer(Game game, Integer playerIndex, List<Trick> completedTricks) {
    if (completedTricks == null || completedTricks.isEmpty()) {
      return 0;
    }

    Integer totalBonus = 0;
    for (Trick trick : completedTricks) {
      if (trick == null || trick.getPlays() == null) {
        continue;
      }

      Integer winnerIndex = findTrickWinner(game, trick);
      if (winnerIndex != null && winnerIndex.equals(playerIndex)) {
        totalBonus += calculateTrickBonusPoints(game, playerIndex, trick);
      }
    }

    return totalBonus;
  }

  private Integer findTrickWinner(Game game, Trick trick) {
    if (trick.getPlays() == null || trick.getPlays().isEmpty()) {
      return null;
    }

    GameRulesInterface rules = getRulesForGame(game);
    Play winningPlay = rules.determineTrickWinner(trick);

    if (winningPlay == null) {
        return null;
    }

    return winningPlay.getPlayerIndex();
  }

  public Integer calculateRoundPoints(Game game, Integer bet, Integer wonTricks, Integer roundNumber) {
    GameRulesInterface rules = getRulesForGame(game);
    return rules.calculateRoundPoints(roundNumber, bet, wonTricks);
  }

  public Integer calculateTrickBonusPoints(Game game, Integer winnerPlayerIndex, Trick trick) {
    GameRulesInterface rules = getRulesForGame(game);
    return rules.calculateTrickBonusPoints(winnerPlayerIndex, trick);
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
}