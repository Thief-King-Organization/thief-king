package com.example.thief_king.service.game.rules.services;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GataLadronaMode;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;
import com.example.thief_king.service.game.rules.utils.TrickRulesHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class ClassicThiefKingRulesServiceTest {

  @InjectMocks
  private ClassicThiefKingRulesService service;

  private CardRulesHelper cardRulesHelper;

  @org.junit.jupiter.api.BeforeEach
  void init() {
    cardRulesHelper = new CardRulesHelper();
    TrickRulesHelper trickHelper = new TrickRulesHelper(cardRulesHelper);

    setField(service, "cardRulesHelper", cardRulesHelper);
    setField(service, "trickHelper", trickHelper);
  }

  private void setField(Object target, String fieldName, Object value) {
    try {
      var field = ClassicThiefKingRulesService.class.getDeclaredField(fieldName);
      field.setAccessible(true);
      field.set(target, value);
    } catch (Exception e) {
      throw new RuntimeException("Failed to inject " + fieldName, e);
    }
  }

  // ─────────────────────────────────────────────
  // Mermaid captures Skull King → +40
  // ─────────────────────────────────────────────

  @Test
  void calculateTrickBonusPoints_mermaidWinsAndCapturesSkullKing_awardsPlus40() {
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.VIUDA_NEGRA, null, null)),
        createPlay(1, createCard(CardCategory.REY_LADRON, null, null))
    );

    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    assertEquals(40, bonus);
  }

  // ─────────────────────────────────────────────
  // Pirate wins and captures Mermaids → +20 each
  // ─────────────────────────────────────────────

  @Test
  void calculateTrickBonusPoints_pirateWinsAndCapturesMermaids_awardsPlus20PerMermaid() {
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.LADRON, null, null)),
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null)),
        createPlay(2, createCard(CardCategory.VIUDA_NEGRA, null, null))
    );

    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    assertEquals(40, bonus);
  }

  // ─────────────────────────────────────────────
  // Skull King wins and captures Thieves → +30 each
  // ─────────────────────────────────────────────

  @Test
  void calculateTrickBonusPoints_skullKingWinsAndCapturesThieves_awardsPlus30PerThief() {
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.REY_LADRON, null, null)),
        createPlay(1, createCard(CardCategory.LADRON, null, null)),
        createPlay(2, createCard(CardCategory.LADRON, null, null))
    );

    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    assertEquals(60, bonus);
  }

  // ─────────────────────────────────────────────
  // No bonus when wrong player wins
  // ─────────────────────────────────────────────

  @Test
  void calculateTrickBonusPoints_mermaidWinsButNoSkullKing_noMermaidBonus() {
    Integer winnerPlayerIndex = 1;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.LADRON, null, null)),
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null))
    );

    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    assertEquals(0, bonus);
  }

  @Test
  void calculateTrickBonusPoints_skullKingWinsAndCapturesThieves_awardsPlus30() {
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.REY_LADRON, null, null)),
        createPlay(1, createCard(CardCategory.LADRON, null, null))
    );

    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    assertEquals(30, bonus);
  }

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

      Play winner = service.determineTrickWinner(trick);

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

      Play winner = service.determineTrickWinner(trick);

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

      Play winner = service.determineTrickWinner(trick);

      assertEquals(null, winner);
  }

  // ─────────────────────────────────────────────
  // Helpers
  // ─────────────────────────────────────────────

  private Trick createTrickWithPlays(Play... plays) {
    Trick trick = new Trick();
    trick.setPlays(new ArrayList<>(List.of(plays)));
    return trick;
  }

  private Play createPlay(Integer playerIndex, Card card) {
    return createPlay(playerIndex, card, null);
  }

  private Play createPlay(Integer playerIndex, Card card, GataLadronaMode mode) {
    return Play.builder()
        .playerIndex(playerIndex)
        .playedCard(card)
        .gataLadronaMode(mode)
        .build();
  }

  private Card createCard(CardCategory category, Suit suit, Integer number) {
    CardType cardType = new CardType();
    cardType.setCategory(category);
    cardType.setSuit(suit);
    cardType.setNumber(number);
    Card card = new Card();
    card.setCardType(cardType);
    return card;
  }

  private Card thiefCard() {
      return specialCard(CardCategory.LADRON);
  }

  private Card blackWidowCard() {
      return specialCard(CardCategory.VIUDA_NEGRA);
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
      CardType type = CardType.builder()
          .id("GUANTE_BLANCO")
          .category(CardCategory.GUANTE_BLANCO)
          .build();

      return Card.builder()
          .cardType(type)
          .build();
  }
}