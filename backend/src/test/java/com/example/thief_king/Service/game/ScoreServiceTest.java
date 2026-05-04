package com.example.thief_king.service.game;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.services.ClassicThiefKingRulesService;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

  @Mock
  private ClassicThiefKingRulesService classicRules;

  private ScoreService scoreService;

  @BeforeEach
  void setUp() {
    // Create a Map with the classicRules strategy
    Map<String, GameRulesInterface> strategies = new HashMap<>();
    strategies.put("classicRules", classicRules);
    scoreService = new ScoreService(strategies);
  }

  // T5.1: Unit test - ScoreService selects correct strategy according to ScoringMethod
  @Test
  void calculateRoundPoints_routesToClassicStrategy_whenGameHasClassicScoringMethod() {
    // GIVEN: A game with CLASSIC scoring method
    Game game = createGame(ScoringMethod.CLASSIC);

    // Mock the classic rules to return specific points
    when(classicRules.calculateRoundPoints(1, 3, 2)).thenReturn(60);

    // WHEN
    Integer points = scoreService.calculateRoundPoints(game, 3, 2, 1);

    // THEN: Routes to ClassicThiefKingRulesService
    assertEquals(60, points);
  }

  @Test
  void calculateTrickBonusPoints_routesToClassicStrategy_whenGameHasClassicScoringMethod() {
    // GIVEN: A game with CLASSIC scoring method
    Game game = createGame(ScoringMethod.CLASSIC);
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.LADRON, null, null)),       // Pirate (winner)
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null))    // Mermaid (captured)
    );

    // Mock the classic rules
    when(classicRules.calculateTrickBonusPoints(0, trick)).thenReturn(20);

    // WHEN
    Integer bonus = scoreService.calculateTrickBonusPoints(game, 0, trick);

    // THEN: Routes to ClassicThiefKingRulesService
    assertEquals(20, bonus);
  }

  // @Test
  // void calculateRoundPoints_throwsException_whenNoStrategyFound() {
  //   // GIVEN: A game with unknown scoring method
  //   Game game = createGame(ScoringMethod.CLASSIC);

  //   // THEN: Should throw IllegalStateException
  //   assertThrows(IllegalStateException.class, () ->
  //       scoreService.calculateRoundPoints(game, 3, 2, 1)
  //   );
  // }

  // Helper methods
  private Game createGame(ScoringMethod scoringMethod) {
    Player host = new Player();
    host.setId(1);
    host.setAlias("host");

    return Game.builder()
        .id(1L)
        .anfitrion(host)
        .maxJugadores(4)
        .esPrivada(false)
        .estado(GameStateEnum.EN_CURSO)
        .fechaCreacion(LocalDateTime.now())
        .scoringMethod(scoringMethod)
        .build();
  }

  private Trick createTrickWithPlays(Play... plays) {
    Trick trick = new Trick();
    trick.setPlays(java.util.Arrays.asList(plays));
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