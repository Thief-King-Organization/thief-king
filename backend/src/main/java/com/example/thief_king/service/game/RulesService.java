package com.example.thief_king.service.game;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.Suit;

@Service
public class RulesService {
  // Carta < Triunfo < Ladron < Rey Ladron -- Viuda Negra
  // Viuda Negra < Ladron < Rey Ladron < Viuda Negra
  // Si una se juega una carta de ladron, rey ladron y viuda negra en la misma partida, gana la viuda negra con todos los bonus de captura
  private static final Integer CURRENT_WINS = 1;
  private static final Integer POSSIBLE_WINS = -1;

  public Play determineTrickWinner(Trick trick) {
    validateTrickHasPlays(trick);

    if(isAllEscapes(trick)) {
      return trick.getPlays().get(0); 
    }

    return trick.getPlays().stream()
      .reduce((currentWinner, possibleWinner) -> 
        comparePlays(currentWinner, possibleWinner, trick) >= 0
          ? currentWinner
          : possibleWinner
      ).orElseThrow(() -> new IllegalStateException("No se pudo determinar el ganador de la baza."));
  }
  

  private void validateTrickHasPlays(Trick trick) {
    if (trick.getPlays() == null || trick.getPlays().isEmpty()) {
      throw new IllegalArgumentException("La baza debe tener al menos una jugada.");
    }
  }

  private boolean isAllEscapes(Trick trick) {
    return trick.getPlays().stream()
      .allMatch(play -> play.getPlayedCard().getCardType().getCategory() == CardCategory.HUIDA);
  }

  private Integer comparePlays(Play currentWinner, Play possibleWinner, Trick trick) {
    Card currentWinnerCard = currentWinner.getPlayedCard();
    Card possibleWinnerCard = possibleWinner.getPlayedCard();
    
    if (winBySpecialCardsRules(currentWinnerCard, possibleWinnerCard, trick)) {
      return CURRENT_WINS;
    }

    if (winBySpecialCardsRules(possibleWinnerCard, currentWinnerCard, trick)) {
      return POSSIBLE_WINS;
    }

    return compareNumberCards(currentWinnerCard, possibleWinnerCard);
  }

  private Integer compareNumberCards(Card currentWinnerCard, Card possibleWinnerCard) {
    Suit currentWinnerCardSuit = currentWinnerCard.getCardType().getSuit();
    Suit possibleWinnerCardSuit = possibleWinnerCard.getCardType().getSuit();
    
    if (currentWinnerCardSuit != Suit.NEGRO && possibleWinnerCardSuit == Suit.NEGRO) {
      return POSSIBLE_WINS;
    }
    
    Boolean sameSuit = (currentWinnerCardSuit == possibleWinnerCardSuit);
    Integer currentWinnerCardNumber = currentWinnerCard.getCardType().getNumber();
    Integer possibleWinnerCardNumber = possibleWinnerCard.getCardType().getNumber();

    return (sameSuit && currentWinnerCardNumber < possibleWinnerCardNumber) ? POSSIBLE_WINS : CURRENT_WINS;
  }


  private boolean winBySpecialCardsRules(Card card1, Card card2, Trick trick) {
    if (isEscape(card1)) {
      return false;
    }

    if (isEscape(card2)) {
      return true;
    }

    if (checkBlackWidowVsOthersWithContext(card1, card2, trick)) {
      return true;
    }

    if (checkBlackWidowVsOthersWithContext(card2, card1, trick)) {
      return false;
    }
    
    if (isBlackWidow(card1) && isThiefKing(card2)) {
      return true;
    }

    if (isThiefKing(card1) && isThief(card2)) {
      return true;
    }

    if (isThief(card1) && isBlackWidow(card2)) {
      return true;
    }

    boolean card1IsSpecial = isThiefKing(card1) || isThief(card1) || isBlackWidow(card1);
    return card1IsSpecial && isNumberCard(card2);
  }

  private boolean checkBlackWidowVsOthersWithContext(Card card1, Card card2, Trick trick) {
    if (!isBlackWidow(card1) || isBlackWidow(card2)) {
      return false;
    }

    return hasBlackWidowAndThiefKingAndThief(trick) || hasBlackWidowAndThiefKing(trick);
  }

  private boolean isEscape(Card card) {
    return card.getCardType().getCategory() == CardCategory.HUIDA;
  }

  private boolean isBlackWidow(Card card) {
    return card.getCardType().getCategory() == CardCategory.VIUDA_NEGRA;
  }

  private boolean isThiefKing(Card card) {
    return card.getCardType().getCategory() == CardCategory.REY_LADRON;
  }

  private boolean isThief(Card card) {
    return card.getCardType().getCategory() == CardCategory.LADRON;
  }

  private boolean isNumberCard(Card card) {
    return card.getCardType().getCategory() == CardCategory.NUMERO;
  }

  private boolean hasBlackWidowAndThiefKing(Trick trick) {
    boolean hasBlackWidow = trick.getPlays().stream()
        .anyMatch(play -> isBlackWidow(play.getPlayedCard()));

    boolean hasThiefKing = trick.getPlays().stream()
        .anyMatch(play -> isThiefKing(play.getPlayedCard()));

    return hasBlackWidow && hasThiefKing;
  }

  private boolean hasBlackWidowAndThiefKingAndThief(Trick trick) {
    boolean hasBlackWidowAndThiefKing = hasBlackWidowAndThiefKing(trick);
    
    boolean hasThief = trick.getPlays().stream()
        .anyMatch(play -> isThief(play.getPlayedCard()));

    return hasBlackWidowAndThiefKing && hasThief;
  }
}
