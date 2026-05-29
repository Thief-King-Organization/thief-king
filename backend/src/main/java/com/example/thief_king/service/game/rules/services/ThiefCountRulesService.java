package com.example.thief_king.service.game.rules.services;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.utils.TrickRulesHelper;

@Service("thief_countRules")
public class ThiefCountRulesService implements GameRulesInterface {

  private final TrickRulesHelper trickHelper;

  public ThiefCountRulesService(TrickRulesHelper trickHelper) {
    this.trickHelper = trickHelper;
  }

  @Override
  public Play determineTrickWinner(Trick trick) {
    return trickHelper.determineTrickWinner(trick);
  }

  @Override
  public Integer calculateRoundPoints(Integer roundNumber, Integer bet, Integer wonTricks) {
    int potential = roundNumber * 10;
    int diff = Math.abs(bet - wonTricks);
    if (diff == 0) return potential;
    if (diff == 1) return potential / 2;
    return 0;
  }

  @Override
  public Integer calculateTrickBonusPoints(Integer winnerPlayerIndex, Trick trick) {
    return trickHelper.calculateTrickBonusPoints(winnerPlayerIndex, trick);
  }

  @Override
  public Play determineTrickWinnerIgnoringPolice(Trick trick) {
    return trickHelper.determineTrickWinnerIgnoringPolice(trick);
  }

  @Override
  public double getAccuracyMultiplier(Integer bet, Integer wonTricks) {
    int diff = Math.abs(bet - wonTricks);
    if (diff == 0) return 1.0;
    if (diff == 1) return 0.5;
    return 0.0;
  }
}
