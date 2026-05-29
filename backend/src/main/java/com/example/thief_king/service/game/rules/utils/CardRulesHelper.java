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

  public boolean isEscapePlay(Play play) {
    Card card = play.getPlayedCard();

    return isEscape(card) || (isGataLadrona(card) && play.getGataLadronaMode() == GataLadronaMode.HUIDA);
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

  public boolean isThiefPlay(Play play) {
    Card card = play.getPlayedCard();

    return isThief(card) || (isGataLadrona(card) && play.getGataLadronaMode() == GataLadronaMode.LADRON);
  }

  public boolean isNumberCard(Card card) {
    return card.getCardType().getCategory() == CardCategory.NUMERO;
  }

  public boolean isGataLadrona(Card card) {
    return card.getCardType().getCategory() == CardCategory.GATA_LADRONA;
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

  public Integer countThiefPlays(Trick trick) {
    return (int) trick.getPlays()
        .stream()
        .filter(this::isThiefPlay)
        .count();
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

  public boolean isWhiteGlove(Card card) {
    return card.getCardType().getCategory() == CardCategory.GUANTE_BLANCO;
  }

  public boolean isSpecialCard(Card card) {
    return card.getCardType().getCategory() != CardCategory.NUMERO;
  }

  public Integer findWhiteGlovePlayerIndex(Trick trick) {
      return trick.getPlays().stream()
          .filter(play -> isWhiteGlove(play.getPlayedCard()))
          .map(Play::getPlayerIndex)
          .findFirst()
          .orElse(trick.getLeader());
  }

  public boolean isPolice(Card card) {
    return card.getCardType().getCategory() == CardCategory.POLICIA;
  }

  public Integer findPolicePlayerIndex(Trick trick) {
    return trick.getPlays().stream()
        .filter(play -> isPolice(play.getPlayedCard()))
        .map(Play::getPlayerIndex)
        .findFirst()
        .orElse(trick.getLeader());
  }
}
