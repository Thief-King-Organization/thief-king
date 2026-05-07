package com.example.thief_king.service.game;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.GameStateManager;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.services.ClassicThiefKingRulesService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

  @Mock
  private ClassicThiefKingRulesService classicRules;

  @Mock
  private GameStateManager gameStateManager;

  private ScoreService scoreService;

  private static final Long GAME_ID = 1L;
  private static final String HOST_EMAIL = "host@test.com";

  @org.junit.jupiter.api.BeforeEach
  void init() {
    Map<String, com.example.thief_king.service.game.rules.interfaces.GameRulesInterface> strategies = new HashMap<>();
    strategies.put("classicRules", classicRules);
    scoreService = new ScoreService(strategies, gameStateManager);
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
  // Round Points Calculation (Bet Won Scenario)
  // ────���────────────────────────────────────────

  @Test
  void calculateAllPlayersRoundPoints_betWon_awardsPoints() {
    Game game = createGame(ScoringMethod.CLASSIC);
    GameState gameState = createGameState(2);
    Round round = createRound(1, Map.of(0, 2, 1, 3), Map.of(0, 2, 1, 3));

    when(classicRules.calculateRoundPoints(1, 2, 2)).thenReturn(60);
    when(classicRules.calculateRoundPoints(1, 3, 3)).thenReturn(80);

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    assertEquals(2, results.size());

    RoundScoreDTO player0Result = results.stream()
        .filter(r -> r.alias().equals("Player0"))
        .findFirst()
        .orElseThrow();
    assertEquals(60, player0Result.roundPoints());
    assertEquals(60, player0Result.accumulatedScore());

    RoundScoreDTO player1Result = results.stream()
        .filter(r -> r.alias().equals("Player1"))
        .findFirst()
        .orElseThrow();
    assertEquals(80, player1Result.roundPoints());
    assertEquals(80, player1Result.accumulatedScore());
  }

  // ─────────────────────────────────────────────
  // Round Points Calculation (Bet Lost Scenario)
  // ─────────────────────────────────────────────

  @Test
  void calculateAllPlayersRoundPoints_betLost_awardsZeroPoints() {
    Game game = createGame(ScoringMethod.CLASSIC);
    GameState gameState = createGameState(2);
    Round round = createRound(1, Map.of(0, 2, 1, 3), Map.of(0, 1, 1, 2));

    when(classicRules.calculateRoundPoints(1, 2, 1)).thenReturn(0);
    when(classicRules.calculateRoundPoints(1, 3, 2)).thenReturn(0);

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    assertEquals(2, results.size());

    RoundScoreDTO player0Result = results.stream()
        .filter(r -> r.alias().equals("Player0"))
        .findFirst()
        .orElseThrow();
    assertEquals(0, player0Result.roundPoints());
    assertEquals(0, player0Result.accumulatedScore());

    RoundScoreDTO player1Result = results.stream()
        .filter(r -> r.alias().equals("Player1"))
        .findFirst()
        .orElseThrow();
    assertEquals(0, player1Result.roundPoints());
    assertEquals(0, player1Result.accumulatedScore());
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

  private GameState createGameState(int numPlayers) {
    List<PlayerOnGame> players = new java.util.ArrayList<>();
    for (int i = 0; i < numPlayers; i++) {
      players.add(new PlayerOnGame(i, "Player" + i, 0));
    }
    return GameState.builder()
        .gameId(GAME_ID)
        .players(players)
        .roundNumber(1)
        .build();
  }

  private Round createRound(int roundNumber, Map<Integer, Integer> bets, Map<Integer, Integer> wonTricks) {
    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(RoundPhase.PUNTUACION)
        .bets(bets)
        .wonTricks(wonTricks)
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