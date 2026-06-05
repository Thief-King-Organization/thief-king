package com.example.thief_king.service.game.rules.interfaces;

import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;

public interface GameRulesInterface {
  Play determineTrickWinner(Trick trick);

  Integer calculateRoundPoints(Integer roundNumber, Integer bet, Integer wonTricks);

  Integer calculateTrickBonusPoints(Integer winnerPlayerIndex, Trick trick);

  default double getAccuracyMultiplier(Integer bet, Integer wonTricks) {
    return bet.equals(wonTricks) ? 1.0 : 0.0;
  }
  Play determineTrickWinnerIgnoringPolice(Trick trick);
}
