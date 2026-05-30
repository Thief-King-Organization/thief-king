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
import com.example.thief_king.service.game.rules.services.ClassicThiefKingRulesService;
import com.example.thief_king.service.game.rules.services.ThiefCountRulesService;
import com.example.thief_king.service.game.score.ScoreService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Map;

import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ScoreServiceTest {

  @Mock
  private ClassicThiefKingRulesService classicRules;

  @Mock
  private ThiefCountRulesService thiefCountRules;

  private ScoreService scoreService;

  private static final Long GAME_ID = 1L;

  @org.junit.jupiter.api.BeforeEach
  void init() {
    Map<String, com.example.thief_king.service.game.rules.interfaces.GameRulesInterface> strategies = new HashMap<>();
    strategies.put("classicRules", classicRules);
    strategies.put("thief_countRules", thiefCountRules);
    scoreService = new ScoreService(strategies);
  }

  // ─────────────────────────────────────────────
  // Strategy Routing
  // ─────────────────────────────────────────────

  @Test
  void calculateRoundPointsRoutesToClassicStrategy() {
    Game game = createGame(ScoringMethod.CLASSIC);

    when(classicRules.calculateRoundPoints(1, 3, 2)).thenReturn(60);

    Integer points = scoreService.calculateRoundPoints(game, 3, 2, 1);

    assertEquals(60, points);
  }

  @Test
  void calculateTrickBonusPointsRoutesToClassicStrategy() {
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
  void calculateAllPlayersRoundPointsBetWonAwardsPoints() {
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
    assertEquals(60, player0Result.roundBasePoints());
    assertEquals(60, player0Result.accumulatedScore());

    RoundScoreDTO player1Result = results.stream()
        .filter(r -> r.alias().equals("Player1"))
        .findFirst()
        .orElseThrow();
    assertEquals(80, player1Result.roundBasePoints());
    assertEquals(80, player1Result.accumulatedScore());
  }

  // ─────────────────────────────────────────────
  // Round Points Calculation (Bet Lost Scenario)
  // ─────────────────────────────────────────────

  @Test
  void calculateAllPlayersRoundPointsBetLostAwardsZeroPoints() {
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
    assertEquals(0, player0Result.roundBasePoints());
    assertEquals(0, player0Result.accumulatedScore());

    RoundScoreDTO player1Result = results.stream()
        .filter(r -> r.alias().equals("Player1"))
        .findFirst()
        .orElseThrow();
    assertEquals(0, player1Result.roundBasePoints());
    assertEquals(0, player1Result.accumulatedScore());
  }

  // ─────────────────────────────────────────────
  // Winners Determination
  // ─────────────────────────────────────────────

  @Test
  void shouldMarkOnlyPlayerWithHighestRoundPointsAsWinner() {
    // Given
    Game game = new Game();
    game.setScoringMethod(ScoringMethod.CLASSIC);

    PlayerOnGame player1 = new PlayerOnGame(1, "USER1", 0);
    PlayerOnGame player2 = new PlayerOnGame(2, "USER2", 0);
    PlayerOnGame player3 = new PlayerOnGame(3, "USER3", 0);

    GameState gameState = new GameState();
    gameState.setPlayers(List.of(player1, player2, player3));

    Round round = new Round();
    round.setRoundNumber(1);
    round.setBets(Map.of(0, 1, 1, 2, 2, 3));
    round.setWonTricks(Map.of(0, 1, 1, 1, 2, 0));
    round.setCompletedTricks(List.of());

    when(classicRules.calculateRoundPoints(1, 1, 1)).thenReturn(30);
    when(classicRules.calculateRoundPoints(1, 2, 1)).thenReturn(10);
    when(classicRules.calculateRoundPoints(1, 3, 0)).thenReturn(-10);

    // When
    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    // Then
    RoundScoreDTO user1 = findScoreByAlias(results, "USER1");
    RoundScoreDTO user2 = findScoreByAlias(results, "USER2");
    RoundScoreDTO user3 = findScoreByAlias(results, "USER3");

    assertTrue(user1.isWinner());
    assertFalse(user2.isWinner());
    assertFalse(user3.isWinner());
  }

  @Test
  void shouldMarkMultiplePlayersAsWinnersWhenTheyTieWithHighestRoundPoints() {
    // Given
    Game game = new Game();
    game.setScoringMethod(ScoringMethod.CLASSIC);

    PlayerOnGame player1 = new PlayerOnGame(1, "USER1", 0);
    PlayerOnGame player2 = new PlayerOnGame(2, "USER2", 0);
    PlayerOnGame player3 = new PlayerOnGame(3, "USER3", 0);

    GameState gameState = new GameState();
    gameState.setPlayers(List.of(player1, player2, player3));

    Round round = new Round();
    round.setRoundNumber(1);
    round.setBets(Map.of(0, 1, 1, 2, 2, 3));
    round.setWonTricks(Map.of(0, 1, 1, 1, 2, 0));
    round.setCompletedTricks(List.of());

    when(classicRules.calculateRoundPoints(1, 1, 1)).thenReturn(20);
    when(classicRules.calculateRoundPoints(1, 2, 1)).thenReturn(20);
    when(classicRules.calculateRoundPoints(1, 3, 0)).thenReturn(-10);

    // When
    List<RoundScoreDTO> results =
        scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    // Then
    RoundScoreDTO user1 = findScoreByAlias(results, "USER1");
    RoundScoreDTO user2 = findScoreByAlias(results, "USER2");
    RoundScoreDTO user3 = findScoreByAlias(results, "USER3");

    assertTrue(user1.isWinner());
    assertTrue(user2.isWinner());
    assertFalse(user3.isWinner());
  }

  // ─────────────────────────────────────────────
  // THIEF_COUNT — Bonus accuracy scaling
  // ─────────────────────────────────────────────

  @Test
  void calculateAllPlayersRoundPointsThiefCountOffByOne_scalesBonusByAccuracyMultiplier() {
    Game game = createGame(ScoringMethod.THIEF_COUNT);
    GameState gameState = createGameState(1);

    Play winningPlay = createPlay(0, createCard(CardCategory.LADRON, null, null));
    Trick completedTrick = createTrickWithPlays(winningPlay);

    Round round = createRoundWithTricks(1,
        Map.of(0, 2),       // bet 2
        Map.of(0, 1),       // won 1 → off-by-1, accuracy 0.5
        List.of(completedTrick));

    // Mock ThiefCountRulesService behavior
    when(thiefCountRules.calculateRoundPoints(1, 2, 1)).thenReturn(5);   // 10/2 = 5
    when(thiefCountRules.getAccuracyMultiplier(2, 1)).thenReturn(0.5);   // off-by-1 → 0.5
    when(thiefCountRules.determineTrickWinner(any())).thenReturn(winningPlay);
    when(thiefCountRules.calculateTrickBonusPoints(anyInt(), any())).thenReturn(20); // raw bonus = 20

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    assertEquals(1, results.size());
    RoundScoreDTO score = results.get(0);
    assertEquals(5, score.roundBasePoints());
    // Raw bonus 20 × accuracy 0.5 = 10
    assertEquals(10, score.trickBonusPoints());
    assertEquals(15, score.roundTotalPoints()); // 5 + 10
  }

  @Test
  void calculateAllPlayersRoundPointsThiefCountExactBet_awardsFullBonus() {
    Game game = createGame(ScoringMethod.THIEF_COUNT);
    GameState gameState = createGameState(1);

    Play winningPlay = createPlay(0, createCard(CardCategory.LADRON, null, null));
    Trick completedTrick = createTrickWithPlays(winningPlay);

    Round round = createRoundWithTricks(1,
        Map.of(0, 2),       // bet 2
        Map.of(0, 2),       // won 2 → exact, accuracy 1.0
        List.of(completedTrick));

    when(thiefCountRules.calculateRoundPoints(1, 2, 2)).thenReturn(10);   // 1*10 = 10
    when(thiefCountRules.getAccuracyMultiplier(2, 2)).thenReturn(1.0);    // exact → 1.0
    when(thiefCountRules.determineTrickWinner(any())).thenReturn(winningPlay);
    when(thiefCountRules.calculateTrickBonusPoints(anyInt(), any())).thenReturn(20);

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    assertEquals(1, results.size());
    RoundScoreDTO score = results.get(0);
    assertEquals(10, score.roundBasePoints());
    // Raw bonus 20 × accuracy 1.0 = 20 (full bonus)
    assertEquals(20, score.trickBonusPoints());
    assertEquals(30, score.roundTotalPoints()); // 10 + 20
  }

  @Test
  void calculateAllPlayersRoundPointsThiefCountMissedBet_awardsZeroBonus() {
    Game game = createGame(ScoringMethod.THIEF_COUNT);
    GameState gameState = createGameState(1);

    Play winningPlay = createPlay(0, createCard(CardCategory.LADRON, null, null));
    Trick completedTrick = createTrickWithPlays(winningPlay);

    Round round = createRoundWithTricks(1,
        Map.of(0, 2),       // bet 2
        Map.of(0, 4),       // won 4 → off-by-2, accuracy 0.0
        List.of(completedTrick));

    when(thiefCountRules.calculateRoundPoints(1, 2, 4)).thenReturn(0);    // off-by-2 → 0
    when(thiefCountRules.getAccuracyMultiplier(2, 4)).thenReturn(0.0);    // off-by-2 → 0.0
    when(thiefCountRules.determineTrickWinner(any())).thenReturn(winningPlay);
    when(thiefCountRules.calculateTrickBonusPoints(anyInt(), any())).thenReturn(20);

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    assertEquals(1, results.size());
    RoundScoreDTO score = results.get(0);
    assertEquals(0, score.roundBasePoints());
    // Raw bonus 20 × accuracy 0.0 = 0
    assertEquals(0, score.trickBonusPoints());
    assertEquals(0, score.roundTotalPoints());
  }

  // ─────────────────────────────────────────────
  // Defensive: missing bet returns zero-score instead of null
  // ─────────────────────────────────────────────

  @Test
  void calculateAllPlayersRoundPointsBetMissingReturnsZeroScoreForThatPlayer() {
    Game game = createGame(ScoringMethod.CLASSIC);
    GameState gameState = createGameState(2);
    // Round with bets for player 0 only — player 1's bet is missing
    Round round = createRound(1, Map.of(0, 2), Map.of(0, 2, 1, 1));

    when(classicRules.calculateRoundPoints(1, 2, 2)).thenReturn(60);

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    // Both players must be present in results — no silent exclusion
    assertEquals(2, results.size(), "Both players should have a score entry");

    RoundScoreDTO player0Result = results.stream()
        .filter(r -> r.alias().equals("Player0"))
        .findFirst()
        .orElseThrow();
    // Player 0 had a bet of 2 and won 2 → normal scoring
    assertEquals(60, player0Result.roundBasePoints());
    assertEquals(60, player0Result.accumulatedScore());

    RoundScoreDTO player1Result = results.stream()
        .filter(r -> r.alias().equals("Player1"))
        .findFirst()
        .orElseThrow();
    // Player 1 had no bet → zero-score defaults
    assertEquals(0, player1Result.bet(), "Missing bet should default to 0");
    assertEquals(0, player1Result.wonTricks(), "wonTricks should be 0 for missing bet");
    assertEquals(0, player1Result.roundBasePoints(), "roundBasePoints should be 0 for missing bet");
    assertEquals(0, player1Result.trickBonusPoints(), "trickBonusPoints should be 0 for missing bet");
    assertEquals(0, player1Result.roundTotalPoints(), "roundTotalPoints should be 0 for missing bet");
    assertEquals(0, player1Result.accumulatedScore(), "accumulatedScore should be player's current score (0) for missing bet");
  }

  @Test
  void calculateAllPlayersRoundPointsAllBetsMissingReturnsZeroScoresForAllPlayers() {
    Game game = createGame(ScoringMethod.CLASSIC);
    GameState gameState = createGameState(2);
    // Round with no bets at all
    Round round = createRound(1, Map.of(), Map.of(0, 2, 1, 1));

    List<RoundScoreDTO> results = scoreService.calculateAllPlayersRoundPoints(gameState, game, round);

    assertEquals(2, results.size(), "All players should have a score entry even with no bets");

    for (RoundScoreDTO score : results) {
      assertEquals(0, score.bet(), "Bet should default to 0 when missing");
      assertEquals(0, score.roundBasePoints(), "roundBasePoints should be 0 with no bet");
      assertEquals(0, score.roundTotalPoints(), "roundTotalPoints should be 0 with no bet");
    }
  }

  // ─────────────────────────────────────────────
  // Helpers
  // ─────────────────────────────────────────────

  private RoundScoreDTO findScoreByAlias(List<RoundScoreDTO> scores, String alias) {
    return scores.stream()
        .filter(score -> score.alias().equals(alias))
        .findFirst()
        .orElseThrow();
  }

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

  private Round createRoundWithTricks(int roundNumber, Map<Integer, Integer> bets,
      Map<Integer, Integer> wonTricks, List<Trick> completedTricks) {
    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(RoundPhase.PUNTUACION)
        .bets(bets)
        .wonTricks(wonTricks)
        .completedTricks(completedTricks)
        .build();
  }
}