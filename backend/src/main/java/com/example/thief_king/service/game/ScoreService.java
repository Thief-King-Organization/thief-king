package com.example.thief_king.service.game;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.RoundResult;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.service.GameStateManager;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ScoreService {

  private final Map<String, GameRulesInterface> strategies;
  private final GameStateManager gameStateManager;

  public ScoreService(Map<String, GameRulesInterface> strategies, GameStateManager gameStateManager) {
    this.strategies = strategies;
    this.gameStateManager = gameStateManager;
  }

  public Integer calculateRoundPoints(Game game, Integer bet, Integer wonTricks, Integer roundNumber) {
    GameRulesInterface rules = getRulesForGame(game);
    return rules.calculateRoundPoints(roundNumber, bet, wonTricks);
  }

  public Integer calculateTrickBonusPoints(Game game, Integer winnerPlayerIndex, Trick trick) {
    GameRulesInterface rules = getRulesForGame(game);
    return rules.calculateTrickBonusPoints(winnerPlayerIndex, trick);
  }

  public List<RoundScoreDTO> calculateAllPlayersRoundPoints(GameState gameState, Game game, Round round) {
    List<PlayerOnGame> players = gameState.getPlayers();
    Map<Integer, Integer> bets = round.getBets();
    Map<Integer, Integer> wonTricksMap = round.getWonTricks();
    List<Trick> completedTricks = round.getCompletedTricks() != null ? round.getCompletedTricks() : List.of();

    if (players == null || bets == null || wonTricksMap == null) {
      return new ArrayList<>();
    }

    List<RoundScoreDTO> results = new ArrayList<>();

    for (int i = 0; i < players.size(); i++) {
      PlayerOnGame player = players.get(i);
      Integer bet = bets.get(i);
      Integer wonTricks = wonTricksMap.getOrDefault(i, 0);

      if (bet == null) {
        continue;
      }

      Integer trickBonus = calculateTrickBonusForPlayer(game, i, completedTricks);
      Integer baseRoundPoints = calculateRoundPoints(game, bet, wonTricks, round.getRoundNumber());
      Integer roundPoints = baseRoundPoints + trickBonus;
      Integer accumulatedScore = (player.puntosTotales() != null ? player.puntosTotales() : 0) + roundPoints;

      RoundScoreDTO dto = new RoundScoreDTO(
          player.alias(),
          bet,
          wonTricks,
          roundPoints,
          trickBonus,
          accumulatedScore
      );
      results.add(dto);
    }

    return results;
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

      Integer winnerIndex = findTrickWinner(trick);
      if (winnerIndex != null && winnerIndex.equals(playerIndex)) {
        totalBonus += calculateTrickBonusPoints(game, playerIndex, trick);
      }
    }

    return totalBonus;
  }

  private Integer findTrickWinner(Trick trick) {
    if (trick.getPlays() == null || trick.getPlays().isEmpty()) {
      return null;
    }

    return trick.getPlays().stream()
        .filter(play -> play.getPlayedCard() != null)
        .map(Play::getPlayerIndex)
        .findFirst()
        .orElse(null);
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