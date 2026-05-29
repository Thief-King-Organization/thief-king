package com.example.thief_king.service.game.rules.services;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;
import com.example.thief_king.service.game.rules.utils.TrickRulesHelper;

@Service("classicRules")
public class ClassicThiefKingRulesService implements GameRulesInterface {

  private final CardRulesHelper cardRulesHelper;
  private final TrickRulesHelper trickHelper;

  public ClassicThiefKingRulesService(CardRulesHelper cardRulesHelper, TrickRulesHelper trickHelper) {
    this.cardRulesHelper = cardRulesHelper;
    this.trickHelper = trickHelper;
  }

  @Override
  public Play determineTrickWinner(Trick trick) {
    return trickHelper.determineTrickWinner(trick);
    return classicTrickResolver.determineTrickWinner(trick);
  }

  @Override
  public Play determineTrickWinnerIgnoringPolice(Trick trick) {
    return classicTrickResolver.determineTrickWinnerIgnoringPolice(trick);
  }

  @Override
  public Integer calculateRoundPoints(Integer roundNumber, Integer bet, Integer wonTricks) {
    return bet == 0
        ? calculatePointsIfBetZero(roundNumber, bet, wonTricks)
        : calculatePointsIfBetNonZero(bet, wonTricks);
  }

  @Override
  public Integer calculateTrickBonusPoints(Integer winnerPlayerIndex, Trick trick) {
    return trickHelper.calculateTrickBonusPoints(winnerPlayerIndex, trick);
  }

  private Integer calculatePointsIfBetZero(Integer roundNumber, Integer bet, Integer wonTricks) {
    return wonTricks == 0 ? roundNumber * 10 : -roundNumber * 10;
  }

  private Integer calculatePointsIfBetNonZero(Integer bet, Integer wonTricks) {
    if (bet.equals(wonTricks)) {
      return bet * 20;
    }

    return -10 * Math.abs(bet - wonTricks);
  }

  public boolean playerHasLeadSuit(List<Card> playerHand, Suit leadSuit) {
    if (leadSuit == null) {
      return false;
    }

    return playerHand.stream()
        .filter(cardRulesHelper::isNumberCard)
        .anyMatch(card -> card.getCardType().getSuit() == leadSuit);
  }

  public Card getLeadCard(Trick trick) {
    trickHelper.validateTrickHasPlays(trick);

    return trick.getPlays()
        .stream()
        .map(Play::getPlayedCard)
        .filter(cardRulesHelper::isNumberCard)
        .filter(card -> card.getCardType().getSuit() != Suit.NEGRO)
        .findFirst()
        .orElse(null);
  }
}
