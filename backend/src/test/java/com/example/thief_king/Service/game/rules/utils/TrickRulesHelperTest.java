package com.example.thief_king.service.game.rules.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.Suit;

class TrickRulesHelperTest {

  private TrickRulesHelper helper;

  @BeforeEach
  void setUp() {
    helper = new TrickRulesHelper(new CardRulesHelper());
  }

  // ─────────────────────────────────────────────
  // determineTrickWinner — white glove cases
  // ─────────────────────────────────────────────

  @Test
  void shouldWinHighestNumberCardWhenWhiteGloveIsPlayed() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, numberCard(Suit.AMARILLO, 9), 0),
            play(1, whiteGloveCard(), 1),
            play(2, numberCard(Suit.VERDE, 13), 2),
            play(3, thiefCard(), 3)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertEquals(2, winner.getPlayerIndex());
  }

  @Test
  void shouldWinFirstPlayedNumberCardWhenWhiteGloveCausesTie() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, numberCard(Suit.AMARILLO, 12), 0),
            play(1, whiteGloveCard(), 1),
            play(2, numberCard(Suit.NEGRO, 12), 2)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertEquals(0, winner.getPlayerIndex());
  }

  @Test
  void shouldReturnNullWhenWhiteGloveIsPlayedAndThereAreOnlySpecialCards() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, thiefCard(), 0),
            play(1, whiteGloveCard(), 1),
            play(2, blackWidowCard(), 2)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertNull(winner);
  }

  // ─────────────────────────────────────────────
  // determineTrickWinner — police cases
  // ─────────────────────────────────────────────

  @Test
  void shouldReturnNullWhenPoliceIsLastEffectCard() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, numberCard(Suit.VERDE, 13), 0),
            play(1, thiefKingCard(), 1),
            play(2, policeCard(), 2)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertNull(winner);
  }

  @Test
  void shouldApplyWhiteGloveWhenWhiteGloveIsPlayedAfterPolice() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, policeCard(), 0),
            play(1, numberCard(Suit.AMARILLO, 8), 1),
            play(2, whiteGloveCard(), 2),
            play(3, numberCard(Suit.VERDE, 14), 3)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertEquals(3, winner.getPlayerIndex());
  }

  @Test
  void shouldApplyPoliceWhenPoliceIsPlayedAfterWhiteGlove() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, whiteGloveCard(), 0),
            play(1, numberCard(Suit.AMARILLO, 8), 1),
            play(2, numberCard(Suit.VERDE, 14), 2),
            play(3, policeCard(), 3)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertNull(winner);
  }

  @Test
  void shouldCancelTrickWhenPoliceIsPlayed() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, numberCard(Suit.VERDE, 13), 0),
            play(1, thiefKingCard(), 1),
            play(2, policeCard(), 2)
        ))
        .build();

    Play winner = helper.determineTrickWinner(trick);

    assertNull(winner);
  }

  // ─────────────────────────────────────────────
  // determineTrickWinnerIgnoringPolice
  // ─────────────────────────────────────────────

  @Test
  void shouldDetermineTheoreticalWinnerIgnoringPolice() {
    Trick trick = Trick.builder()
        .plays(List.of(
            play(0, numberCard(Suit.VERDE, 13), 0),
            play(1, numberCard(Suit.NEGRO, 14), 1),
            play(2, thiefKingCard(), 2),
            play(3, policeCard(), 3)
        ))
        .build();

    Play theoreticalWinner = helper.determineTrickWinnerIgnoringPolice(trick);

    assertEquals(2, theoreticalWinner.getPlayerIndex());
  }

  // ─────────────────────────────────────────────
  // Helpers
  // ─────────────────────────────────────────────

  private Play play(Integer playerIndex, Card card, Integer order) {
    return Play.builder()
        .playerIndex(playerIndex)
        .playedCard(card)
        .order(order)
        .build();
  }

  private Card numberCard(Suit suit, Integer number) {
    CardType type = CardType.builder()
        .id(suit.name() + "_" + number)
        .category(CardCategory.NUMERO)
        .suit(suit)
        .number(number)
        .build();

    return Card.builder()
        .cardType(type)
        .build();
  }

  private Card whiteGloveCard() {
    return specialCard(CardCategory.GUANTE_BLANCO);
  }

  private Card policeCard() {
    return specialCard(CardCategory.POLICIA);
  }

  private Card thiefCard() {
    return specialCard(CardCategory.LADRON);
  }

  private Card blackWidowCard() {
    return specialCard(CardCategory.VIUDA_NEGRA);
  }

  private Card thiefKingCard() {
    return specialCard(CardCategory.REY_LADRON);
  }

  private Card specialCard(CardCategory category) {
    CardType type = CardType.builder()
        .id(category.name())
        .category(category)
        .build();

    return Card.builder()
        .cardType(type)
        .build();
  }
}
