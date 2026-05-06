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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

  @Mock
  private ClassicThiefKingRulesService classicRules;

  private ScoreService scoreService;

  private static final Long GAME_ID = 1L;
  private static final String HOST_EMAIL = "host@test.com";

  @org.junit.jupiter.api.BeforeEach
  void init() {
    Map<String, com.example.thief_king.service.game.rules.interfaces.GameRulesInterface> strategies = new HashMap<>();
    strategies.put("classicRules", classicRules);
    scoreService = new ScoreService(strategies);
  }

  // ─────────────────────────────────────────────
  // Strategy Routing
  // ─────────────────────────────────────────────

  @Test
  void calculateRoundPoints_routesToClassicStrategy() {
    Game game = createGame(ScoringMethod.CLASSIC);

    when(classicRules.calculateRoundPoints(1, 3, 2)).thenReturn(60);

    Integer points = scoreService.calculateRoundPoints(game, 3, 2, 1);

    assertEquals(60, points);
  }

  @Test
  void calculateTrickBonusPoints_routesToClassicStrategy() {
    Game game = createGame(ScoringMethod.CLASSIC);
    Trick trick = createTrickWithPlays(
        createPlay(0, createCard(CardCategory.LADRON, null, null)),
        createPlay(1, createCard(CardCategory.VIUDA_NEGRA, null, null))
    );

    when(classicRules.calculateTrickBonusPoints(0, trick)).thenReturn(20);

    Integer bonus = scoreService.calculateTrickBonusPoints(game, 0, trick);

    assertEquals(20, bonus);
  }

  // ─────────────────────────────────────────────
  // Helpers
  // ─────────────────────────────────────────────

  private Game createGame(ScoringMethod scoringMethod) {
    Player host = new Player();
    host.setId(1);
    host.setAlias("host");

    return Game.builder()
        .id(GAME_ID)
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