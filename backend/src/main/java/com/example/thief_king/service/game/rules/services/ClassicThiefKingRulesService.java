package com.example.thief_king.service.game.rules.services;

import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;

@Service("classicRules")
public class ClassicThiefKingRulesService implements GameRulesInterface {

  private final CardRulesHelper cardRulesHelper;
  private final ClassicTrickResolver classicTrickResolver;

  public ClassicThiefKingRulesService(CardRulesHelper cardRulesHelper, ClassicTrickResolver classicTrickResolver){
    this.cardRulesHelper = cardRulesHelper;
    this.classicTrickResolver = classicTrickResolver;
  }

  @Override
  public Play determineTrickWinner(Trick trick) {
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
    validateTrickHasPlays(trick);

    Integer bonus = 0;

    Play winnerPlay = trick.getPlays()
        .stream()
        .filter(play -> play.getPlayerIndex().equals(winnerPlayerIndex))
        .findFirst()
        .orElse(null);

    if (winnerPlay == null) {
      return 0;
    }

    Card winningCard = winnerPlay.getPlayedCard();

    if (cardRulesHelper.isBlackWidow(winningCard) && cardRulesHelper.trickContainsThiefKing(trick)) {
      bonus += 40;
    }

    if (cardRulesHelper.isThiefKing(winningCard)) {
      bonus += cardRulesHelper.countThiefPlays(trick) * 30;
    }

    if (cardRulesHelper.isThiefPlay(winnerPlay)) {
      bonus += cardRulesHelper.countBlackWidows(trick) * 20;
    }

    bonus += calculateCapturedFourteenBonus(trick);

    return bonus;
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

  private void validateTrickHasPlays(Trick trick) {
    if (trick.getPlays() == null || trick.getPlays().isEmpty()) {
      throw new IllegalArgumentException("La baza debe tener al menos una jugada.");
    }
  }

  private Integer calculateCapturedFourteenBonus(Trick trick) {
    return trick.getPlays()
        .stream()
        .map(Play::getPlayedCard)
        .filter(cardRulesHelper::isNumberCard)
        .filter(card -> Integer.valueOf(14).equals(card.getCardType().getNumber()))
        .mapToInt(card -> cardRulesHelper.isTrump(card) ? 20 : 10)
        .sum();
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
    validateTrickHasPlays(trick);

    return trick.getPlays()
        .stream()
        .map(Play::getPlayedCard)
        .filter(cardRulesHelper::isNumberCard)
        .filter(card -> card.getCardType().getSuit() != Suit.NEGRO)
        .findFirst()
        .orElse(null);
  }
}