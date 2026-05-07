package com.example.thief_king.service.game.rules.utils;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GataLadronaMode;
import com.example.thief_king.model.enums.Suit;

@Component
public class CardRulesHelper {
  public boolean isEscape(Card card) {
    return card.getCardType().getCategory() == CardCategory.HUIDA;
  }

  public boolean isBlackWidow(Card card) {
    return card.getCardType().getCategory() == CardCategory.VIUDA_NEGRA;
  }

  public boolean isThiefKing(Card card) {
    return card.getCardType().getCategory() == CardCategory.REY_LADRON;
  }

  public boolean isThief(Card card) {
    return card.getCardType().getCategory() == CardCategory.LADRON;
  }

  public boolean isNumberCard(Card card) {
    return card.getCardType().getCategory() == CardCategory.NUMERO;
  }

  public Suit getLeadSuit(Trick trick) {
    return trick.getPlays().stream()
        .map(Play::getPlayedCard)
        .filter(this::isNumberCard)
        .map(card -> card.getCardType().getSuit())
        .filter(suit -> suit != Suit.NEGRO)
        .findFirst()
        .orElse(null);
  }

  public boolean isTrump(Card card) {
    return card.getCardType().getSuit() == Suit.NEGRO;
  }

  public boolean trickContainsThiefKing(Trick trick) {
    return trick.getPlays()
        .stream()
        .anyMatch(play -> isThiefKing(play.getPlayedCard()));
  }

  public Integer countThieves(Trick trick) {
    return (int) trick.getPlays()
        .stream()
        .filter(play -> isThief(play.getPlayedCard()) && !isGataLadronaAsEscape(play))
        .count();
  }

  private boolean isGataLadronaAsEscape(Play play) {
    return play.getGataLadronaMode() == GataLadronaMode.HUIDA;
  }

  public Integer countBlackWidows(Trick trick) {
    return (int) trick.getPlays()
        .stream()
        .filter(play -> isBlackWidow(play.getPlayedCard()))
        .count();
  }

  public boolean hasBlackWidowAndThiefKing(Trick trick) {
    boolean hasBlackWidow = trick.getPlays().stream()
        .anyMatch(play -> isBlackWidow(play.getPlayedCard()));

    boolean hasThiefKing = trick.getPlays().stream()
        .anyMatch(play -> isThiefKing(play.getPlayedCard()));

    return hasBlackWidow && hasThiefKing;
  }
}
