package com.example.thief_king.service.game.rules.utils;

import java.util.List;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.Suit;

@Component
public class TrickRulesHelper {

  private static final Integer CURRENT_WINS = 1;
  private static final Integer POSSIBLE_WINS = -1;
  private final CardRulesHelper cardRulesHelper;

  public TrickRulesHelper(CardRulesHelper cardRulesHelper) {
    this.cardRulesHelper = cardRulesHelper;
  }

  // ─────────────────────────────────────────────
  // Public — shared trick-resolution logic
  // ─────────────────────────────────────────────

  // ─────────────────────────────────────────────
  // Public — trick resolution with/without police
  // ─────────────────────────────────────────────

  public Play determineTrickWinner(Trick trick) {
    validateTrickHasPlays(trick);

    if (trickContainsSpecialEffectCard(trick)) {
      return determineWinnerWithSpecialEffect(trick);
    }

    if (isAllEscapes(trick)) {
      return trick.getPlays().get(0);
    }

    return trick.getPlays().stream()
        .reduce((currentWinner, possibleWinner) ->
            comparePlays(currentWinner, possibleWinner, trick) >= 0
                ? currentWinner
                : possibleWinner
        ).orElseThrow(() ->
            new IllegalStateException("No se pudo determinar el ganador de la baza."));
  }

  public Play determineTrickWinnerIgnoringPolice(Trick trick) {
    validateTrickHasPlays(trick);

    Trick trickWithoutPolice = Trick.builder()
        .leader(trick.getLeader())
        .turn(trick.getTurn())
        .isClosed(trick.getIsClosed())
        .plays(
            trick.getPlays().stream()
                .filter(play -> !cardRulesHelper.isPolice(play.getPlayedCard()))
                .toList()
        )
        .build();

    if (trickWithoutPolice.getPlays().isEmpty()) {
      return null;
    }

    return determineTrickWinner(trickWithoutPolice);
  }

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

  /**
   * Validates that a trick has at least one play.
   * Public because it is also used by {@code ClassicThiefKingRulesService#getLeadCard}.
   */
  public void validateTrickHasPlays(Trick trick) {
    if (trick.getPlays() == null || trick.getPlays().isEmpty()) {
      throw new IllegalArgumentException("La baza debe tener al menos una jugada.");
    }
  }

  // ─────────────────────────────────────────────
  // Private — helpers used by determineTrickWinner
  // ─────────────────────────────────────────────

  private boolean isAllEscapes(Trick trick) {
    return trick.getPlays().stream()
        .allMatch(cardRulesHelper::isEscapePlay);
  }

  private Integer comparePlays(Play currentWinner, Play possibleWinner, Trick trick) {
    if (winByClassicSpecialCardsRules(currentWinner, possibleWinner, trick)) {
      return CURRENT_WINS;
    }

    if (winByClassicSpecialCardsRules(possibleWinner, currentWinner, trick)) {
      return POSSIBLE_WINS;
    }

    return compareNumberCards(currentWinner.getPlayedCard(), possibleWinner.getPlayedCard(), trick);
  }

  private Integer compareNumberCards(Card currentWinnerCard, Card possibleWinnerCard, Trick trick) {
    if (!cardRulesHelper.isNumberCard(currentWinnerCard) || !cardRulesHelper.isNumberCard(possibleWinnerCard)) {
      return CURRENT_WINS;
    }

    Suit leadSuit = cardRulesHelper.getLeadSuit(trick);

    Suit currentSuit = currentWinnerCard.getCardType().getSuit();
    Suit possibleSuit = possibleWinnerCard.getCardType().getSuit();

    boolean currentIsTrump = cardRulesHelper.isTrump(currentWinnerCard);
    boolean possibleIsTrump = cardRulesHelper.isTrump(possibleWinnerCard);

    if (currentIsTrump && !possibleIsTrump) {
      return CURRENT_WINS;
    }

    if (!currentIsTrump && possibleIsTrump) {
      return POSSIBLE_WINS;
    }

    boolean currentFollowsLead = currentSuit == leadSuit;
    boolean possibleFollowsLead = possibleSuit == leadSuit;

    if (currentFollowsLead && !possibleFollowsLead) {
      return CURRENT_WINS;
    }

    if (!currentFollowsLead && possibleFollowsLead) {
      return POSSIBLE_WINS;
    }

    Integer currentNumber = currentWinnerCard.getCardType().getNumber();
    Integer possibleNumber = possibleWinnerCard.getCardType().getNumber();

    return currentNumber >= possibleNumber ? CURRENT_WINS : POSSIBLE_WINS;
  }

  private boolean winByClassicSpecialCardsRules(Play play1, Play play2, Trick trick) {
    Card card1 = play1.getPlayedCard();
    Card card2 = play2.getPlayedCard();

    if (cardRulesHelper.isEscapePlay(play1)) {
      return false;
    }

    if (cardRulesHelper.isEscapePlay(play2)) {
      return true;
    }

    if (checkBlackWidowVsOthersWithContext(play1, play2, trick)) {
      return true;
    }

    if (checkBlackWidowVsOthersWithContext(play2, play1, trick)) {
      return false;
    }

    if (cardRulesHelper.isBlackWidow(card1) && cardRulesHelper.isThiefKing(card2)) {
      return true;
    }

    if (cardRulesHelper.isThiefKing(card1) && cardRulesHelper.isThiefPlay(play2)) {
      return true;
    }

    if (cardRulesHelper.isThiefPlay(play1) && cardRulesHelper.isBlackWidow(card2)) {
      return true;
    }

    boolean play1IsSpecial = cardRulesHelper.isThiefKing(card1) || cardRulesHelper.isThiefPlay(play1) || cardRulesHelper.isBlackWidow(card1);
    return play1IsSpecial && cardRulesHelper.isNumberCard(card2);
  }

  private boolean checkBlackWidowVsOthersWithContext(Play play1, Play play2, Trick trick) {
    Card card1 = play1.getPlayedCard();
    Card card2 = play2.getPlayedCard();

    if (!cardRulesHelper.isBlackWidow(card1) || cardRulesHelper.isBlackWidow(card2)) {
      return false;
    }
    return cardRulesHelper.hasBlackWidowAndThiefKing(trick);
  }

  private boolean trickContainsSpecialEffectCard(Trick trick) {
    return trick.getPlays().stream()
        .map(Play::getPlayedCard)
        .anyMatch(card ->
            cardRulesHelper.isWhiteGlove(card)
                || cardRulesHelper.isPolice(card)
        );
  }

  private Play findLastEffectPlay(Trick trick) {
    return trick.getPlays().stream()
        .filter(play ->
            cardRulesHelper.isWhiteGlove(play.getPlayedCard())
                || cardRulesHelper.isPolice(play.getPlayedCard())
        )
        .reduce((current, possible) ->
            possible.getOrder() > current.getOrder()
                ? possible
                : current
        )
        .orElse(null);
  }

  private Play determineWinnerWithSpecialEffect(Trick trick) {
    Play lastEffectPlay = findLastEffectPlay(trick);

    if (lastEffectPlay == null) {
      return determineWinnerWithClassicRules(trick);
    }

    Card lastEffectCard = lastEffectPlay.getPlayedCard();

    if (cardRulesHelper.isWhiteGlove(lastEffectCard)) {
      return determineWinnerWithWhiteGlove(trick);
    }

    if (cardRulesHelper.isPolice(lastEffectCard)) {
      return null;
    }

    return determineWinnerWithClassicRules(trick);
  }

  private Play determineWinnerWithClassicRules(Trick trick) {
    if (isAllEscapes(trick)) {
      return trick.getPlays().get(0);
    }

    return trick.getPlays().stream()
        .reduce((currentWinner, possibleWinner) ->
            comparePlays(currentWinner, possibleWinner, trick) >= 0
                ? currentWinner
                : possibleWinner
        )
        .orElseThrow(() -> new IllegalStateException("No se pudo determinar el ganador de la baza."));
  }

  private Play determineWinnerWithWhiteGlove(Trick trick) {
    List<Play> numberPlays = trick.getPlays().stream()
        .filter(play -> cardRulesHelper.isNumberCard(play.getPlayedCard()))
        .toList();

    if (numberPlays.isEmpty()) {
      return null;
    }

    return numberPlays.stream()
        .reduce((currentWinner, possibleWinner) -> {
          Integer currentNumber = currentWinner.getPlayedCard().getCardType().getNumber();
          Integer possibleNumber = possibleWinner.getPlayedCard().getCardType().getNumber();

          if (possibleNumber > currentNumber) {
            return possibleWinner;
          }

          return currentWinner;
        })
        .orElse(null);
  }

  // ─────────────────────────────────────────────
  // Private — helper used by calculateTrickBonusPoints
  // ─────────────────────────────────────────────

  private Integer calculateCapturedFourteenBonus(Trick trick) {
    return trick.getPlays()
        .stream()
        .map(Play::getPlayedCard)
        .filter(cardRulesHelper::isNumberCard)
        .filter(card -> Integer.valueOf(14).equals(card.getCardType().getNumber()))
        .mapToInt(card -> cardRulesHelper.isTrump(card) ? 20 : 10)
        .sum();
  }

}
