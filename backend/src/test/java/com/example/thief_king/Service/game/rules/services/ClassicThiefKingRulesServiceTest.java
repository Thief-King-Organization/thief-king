package com.example.thief_king.service.game.rules.services;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ClassicThiefKingRulesServiceTest {

  @Mock
  private CardRulesHelper cardRulesHelper;

  private ClassicThiefKingRulesService service;

  @BeforeEach
  void setUp() {
    service = new ClassicThiefKingRulesService(cardRulesHelper);
  }

  // ============ T2.1: [RED] Test: Sirena (Mermaid/BlackWidow) captures Skull King → +40 bonus ============
  @Test
  void calculateTrickBonusPoints_mermaidCapturesSkullKing_awardsPlus40Bonus() {
    // GIVEN: A trick where BlackWidow (Sirena) wins against Skull King
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.VIUDA_NEGRA, null, null)),  // Winner: Mermaid at playerIndex 0
        createPlay(1, createCard(CardCategory.REY_LADRON, null, null))     // Loser: Skull King at playerIndex 1
    );

    // Mock the winning card identification
    when(cardRulesHelper.isBlackWidow(trick.getPlays().get(0).getPlayedCard())).thenReturn(true);
    when(cardRulesHelper.isBlackWidow(trick.getPlays().get(1).getPlayedCard())).thenReturn(false);
    when(cardRulesHelper.trickContainsThiefKing(trick)).thenReturn(true);

    // WHEN
    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    // THEN: +40 bonus for Mermaid capturing Skull King
    assertEquals(40, bonus, "Mermaid capturing Skull King should award +40 bonus");
  }

  // ============ T2.3: [RED] Test: Pirate wins trick with Mermaids → +20 per Mermaid captured ============
  @Test
  void calculateTrickBonusPoints_pirateWinsAndCapturesMermaids_awardsPlus20PerMermaid() {
    // GIVEN: A trick where Pirate wins against 2 Mermaids
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.LADRON, null, null)),       // Winner: Pirate at playerIndex 0
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null)),    // Mermaid 1 at playerIndex 1
        createPlay(2, createCard(CardCategory.VIUDA_NEGRA, null, null))     // Mermaid 2 at playerIndex 2
    );

    // Mock card identity checks
    when(cardRulesHelper.isThief(trick.getPlays().get(0).getPlayedCard())).thenReturn(true);
    when(cardRulesHelper.isThief(trick.getPlays().get(1).getPlayedCard())).thenReturn(false);
    when(cardRulesHelper.isThief(trick.getPlays().get(2).getPlayedCard())).thenReturn(false);

    // Mock: 2 BlackWidows in the trick
    when(cardRulesHelper.countBlackWidows(trick)).thenReturn(2);

    // WHEN
    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    // THEN: +20 per captured Mermaid = +40
    assertEquals(40, bonus, "Pirate capturing 2 Mermaids should award +40 bonus (+20 each)");
  }

  // ============ T2.5: [RED] Test: Skull King wins trick with Thieves → +30 per Thief captured ============
  @Test
  void calculateTrickBonusPoints_skullKingWinsAndCapturesThieves_awardsPlus30PerThief() {
    // GIVEN: A trick where Skull King wins against 2 Thieves
    Integer winnerPlayerIndex = 0;
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.REY_LADRON, null, null)),  // Winner: Skull King at playerIndex 0
        createPlay(1, createCard(CardCategory.LADRON, null, null)),       // Thief 1 at playerIndex 1
        createPlay(2, createCard(CardCategory.LADRON, null, null))        // Thief 2 at playerIndex 2
    );

    // Mock card identity checks
    when(cardRulesHelper.isThiefKing(trick.getPlays().get(0).getPlayedCard())).thenReturn(true);
    when(cardRulesHelper.isThiefKing(trick.getPlays().get(1).getPlayedCard())).thenReturn(false);
    when(cardRulesHelper.isThiefKing(trick.getPlays().get(2).getPlayedCard())).thenReturn(false);

    // Mock: 2 Thieves in the trick
    when(cardRulesHelper.countThieves(trick)).thenReturn(2);

    // WHEN
    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    // THEN: +30 per captured Thief = +60
    assertEquals(60, bonus, "Skull King capturing 2 Thieves should award +60 bonus (+30 each)");
  }

  // ============ T2.7: [RED] Test: Pirate does NOT win but there are Mermaids → no +20 bonus ============
  @Test
  void calculateTrickBonusPoints_pirateLosesButMermaidsInTrick_noPirateBonus() {
    // GIVEN: A trick where Mermaid wins (not Pirate), but there are Mermaids in the trick
    Integer winnerPlayerIndex = 1; // Player 1 is the winner (Mermaid)
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.LADRON, null, null)),      // Pirate (loser) at playerIndex 0
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null))   // Mermaid (winner) at playerIndex 1
    );

    // The winner is the Mermaid (playerIndex 1), not the Pirate (playerIndex 0)
    // So the pirate should NOT get the +20 bonus
    when(cardRulesHelper.isThief(trick.getPlays().get(1).getPlayedCard())).thenReturn(false);
    when(cardRulesHelper.isThief(trick.getPlays().get(0).getPlayedCard())).thenReturn(true);
    when(cardRulesHelper.isBlackWidow(trick.getPlays().get(1).getPlayedCard())).thenReturn(true);

    // WHEN
    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    // THEN: No bonus since the Pirate (who would get it) didn't win
    assertEquals(0, bonus, "Pirate should not receive bonus when they lose the trick");
  }

  // ============ T2.8: [RED] Test: Skull King does NOT win but there are Thieves → no +30 bonus ============
  @Test
  void calculateTrickBonusPoints_skullKingLosesButThievesInTrick_noSkullKingBonus() {
    // GIVEN: A trick where Mermaid wins (not Skull King), but there are Thieves in the trick
    Integer winnerPlayerIndex = 1; // Player 1 is the winner (Mermaid)
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.REY_LADRON, null, null)),  // Skull King (loser) at playerIndex 0
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null))    // Mermaid (winner) at playerIndex 1
    );

    // The winner is the Mermaid (playerIndex 1), not the Skull King (playerIndex 0)
    // So the Skull King should NOT get the +30 bonus
    when(cardRulesHelper.isThiefKing(trick.getPlays().get(1).getPlayedCard())).thenReturn(false);
    when(cardRulesHelper.isThiefKing(trick.getPlays().get(0).getPlayedCard())).thenReturn(true);
    when(cardRulesHelper.isBlackWidow(trick.getPlays().get(1).getPlayedCard())).thenReturn(true);

    // WHEN
    Integer bonus = service.calculateTrickBonusPoints(winnerPlayerIndex, trick);

    // THEN: No bonus since the Skull King (who would get it) didn't win
    assertEquals(0, bonus, "Skull King should not receive bonus when they lose the trick");
  }

  // ============ Helper methods ============
  private Trick createTrickWithPlays(Play... plays) {
    Trick trick = new Trick();
    trick.setPlays(new ArrayList<>(List.of(plays)));
    return trick;
  }

  private Play createPlay(Integer playerIndex, Card card) {
    return Play.builder()
        .playerIndex(playerIndex)
        .playedCard(card)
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
}