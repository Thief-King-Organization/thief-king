package com.example.thief_king.service.game.rules.interfaces;

import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;

public interface GameRulesInterface {
  Play determineTrickWinner(Trick trick);

  Integer calculateRoundPoints(Integer roundNumber, Integer bet, Integer wonTricks);

  Integer calculateTrickBonusPoints(Integer winnerPlayerIndex, Trick trick);

  Play determineTrickWinnerIgnoringPolice(Trick trick);
}
