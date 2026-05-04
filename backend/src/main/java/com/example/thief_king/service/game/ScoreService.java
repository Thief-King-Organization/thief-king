package com.example.thief_king.service.game;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;

import java.util.Map;

@Service
public class ScoreService {

  private final Map<String, GameRulesInterface> strategies;

  public ScoreService(Map<String, GameRulesInterface> strategies) {
    this.strategies = strategies;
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