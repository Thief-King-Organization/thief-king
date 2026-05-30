package com.example.thief_king.service;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Deck;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.result.GameResultService;
import com.example.thief_king.service.game.round.RoundFactory;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameStateManagerTest {

  @Mock private GameResultService gameResultService;
  @Mock private RoundFactory roundFactory;

  private GameStateManager gameStateManager;
  private List<CardType> tipoCartas;
  private List<PlayerOnGame> jugadores;

  private static final Long PARTIDA_ID = 1L;

  @BeforeEach
  void setUp() {
    gameStateManager = new GameStateManager(roundFactory, null, gameResultService);
    tipoCartas = createCompleteCardTypes();
    jugadores = List.of(
        new PlayerOnGame(1, "Player1", 0),
        new PlayerOnGame(2, "Player2", 0),
        new PlayerOnGame(3, "Player3", 0));
  }

  private void stubRoundFactoryToCreateRound() {
    when(roundFactory.createRound(anyInt(), anyInt(), any(Deck.class)))
        .thenAnswer(inv -> {
            int ronda = inv.getArgument(0);
            int n = inv.getArgument(1);
            Deck deck = inv.getArgument(2);
            List<com.example.thief_king.model.entity.partida.Hand> hands = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                List<com.example.thief_king.model.entity.partida.Card> cards = new ArrayList<>();
                for (int j = 0; j < ronda; j++) {
                    cards.add(deck.robar());
                }
                hands.add(com.example.thief_king.model.entity.partida.Hand.builder()
                    .playerIndex(i).cards(cards).build());
            }
            return com.example.thief_king.model.entity.partida.Round.builder()
                .roundNumber(ronda).roundPhase(com.example.thief_king.model.enums.RoundPhase.APUESTAS)
                .leader((ronda - 1) % n).turn(null)
                .bets(new java.util.HashMap<>()).wonTricks(new java.util.HashMap<>())
                .hands(hands).results(new java.util.ArrayList<>())
                .completedTricks(new java.util.ArrayList<>())
                .summaryAcknowledgements(new java.util.HashSet<>())
                .build();
        });
  }

  @Test
  void createGameCreatesStateWithCorrectPlayers() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    assertNotNull(estado);
    assertEquals(PARTIDA_ID, estado.getGameId());
    assertEquals(3, estado.getPlayers().size());
    assertEquals(1, estado.getRoundNumber());
  }

  @Test
  void createGameDealsOneCardPerPlayerInRound1() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    assertEquals(3, estado.getCurrentRound().getHands().size());
    for (var mano : estado.getCurrentRound().getHands()) {
      assertEquals(1, mano.getCards().size(), "Round 1 should deal exactly 1 card per player");
    }
  }

  @Test
  void createGameDealtCardsAreUnique() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    Set<Integer> cartasRepartidas = new HashSet<>();
    for (var mano : estado.getCurrentRound().getHands()) {
      for (var carta : mano.getCards()) {
        assertTrue(cartasRepartidas.add(carta.getId()),
            "Card should not appear in multiple hands: " + carta.getId());
      }
    }
    assertEquals(3, cartasRepartidas.size());
  }

  @Test
  void createGameDeckHasCorrectRemainingCards() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    assertEquals(67, estado.getDeck().cartasRestantes());
  }

  @Test
  void createGamePhaseIsBetting() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    assertEquals(RoundPhase.APUESTAS, estado.getCurrentRound().getRoundPhase());
  }

  @Test
  void getGameReturnsCreatedState() {
    stubRoundFactoryToCreateRound();
    gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    GameState retrieved = gameStateManager.getGameState(PARTIDA_ID);
    assertNotNull(retrieved);
    assertEquals(PARTIDA_ID, retrieved.getGameId());
  }

  @Test
  void getGameThrowsWhenNotFound() {
    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> gameStateManager.getGameState(999L)
    );
    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
  }

  @Test
  void shouldAccumulateScoresAcrossTwoRounds() {
    Round mockRound = Round.builder()
        .roundNumber(1)
        .hands(new ArrayList<>())
        .build();
    when(roundFactory.createRound(anyInt(), anyInt(), any(Deck.class)))
        .thenReturn(mockRound);

    gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    // Round 1: each player gets accumulatedScore=60
    List<RoundScoreDTO> round1Scores = List.of(
        new RoundScoreDTO("Player1", null, null, null, null, null, 60, null, null),
        new RoundScoreDTO("Player2", null, null, null, null, null, 60, null, null),
        new RoundScoreDTO("Player3", null, null, null, null, null, 60, null, null)
    );
    gameStateManager.applyRoundScores(PARTIDA_ID, round1Scores);

    GameState state = gameStateManager.getGameState(PARTIDA_ID);
    for (PlayerOnGame player : state.getPlayers()) {
      assertEquals(60, player.puntosTotales(),
          "After round 1, player " + player.alias() + " should have 60 total points");
    }

    // Round 2: accumulatedScore reflects sum (60 + 80 = 140)
    List<RoundScoreDTO> round2Scores = List.of(
        new RoundScoreDTO("Player1", null, null, null, null, null, 140, null, null),
        new RoundScoreDTO("Player2", null, null, null, null, null, 140, null, null),
        new RoundScoreDTO("Player3", null, null, null, null, null, 140, null, null)
    );
    gameStateManager.applyRoundScores(PARTIDA_ID, round2Scores);

    state = gameStateManager.getGameState(PARTIDA_ID);
    for (PlayerOnGame player : state.getPlayers()) {
      assertEquals(140, player.puntosTotales(),
          "After round 2, player " + player.alias() + " should have 140 total points");
    }
  }

  // ─────────────────────────────────────────────
  // Defensive: missing player score does not crash
  // ─────────────────────────────────────────────

  @Test
  void applyRoundScoresWhenPlayerScoreMissingSkipsThatPlayerWithoutCrashing() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    // Only provide scores for player 0 and player 2 — player 1 (alias "Player2") is missing
    List<RoundScoreDTO> incompleteScores = List.of(
        new RoundScoreDTO("Player1", 2, 2, 60, 0, 60, 60, false, false),
        new RoundScoreDTO("Player3", null, null, null, null, null, 0, false, false)
    );

    // Must not throw
    assertDoesNotThrow(() -> gameStateManager.applyRoundScores(PARTIDA_ID, incompleteScores));

    GameState state = gameStateManager.getGameState(PARTIDA_ID);
    List<PlayerOnGame> updatedPlayers = state.getPlayers();

    // Player 0 ("Player1") had a score → updated to 60
    PlayerOnGame player0 = updatedPlayers.stream()
        .filter(p -> p.alias().equals("Player1"))
        .findFirst()
        .orElseThrow();
    assertEquals(60, player0.puntosTotales(), "Matched player should be updated");

    // Player 1 ("Player2") had no score → must still be present with original 0
    PlayerOnGame player1 = updatedPlayers.stream()
        .filter(p -> p.alias().equals("Player2"))
        .findFirst()
        .orElseThrow();
    assertEquals(0, player1.puntosTotales(), "Player with missing score should retain original points");

    // Player 2 ("Player3") had a score → updated to 0
    PlayerOnGame player2 = updatedPlayers.stream()
        .filter(p -> p.alias().equals("Player3"))
        .findFirst()
        .orElseThrow();
    assertEquals(0, player2.puntosTotales(), "Player with zero score should be updated");
  }

  @Test
  void applyRoundScoresWhenAllScoresMissingDoesNotCrashAndPreservesAllPlayers() {
    stubRoundFactoryToCreateRound();
    GameState estado = gameStateManager.createGame(PARTIDA_ID, jugadores, tipoCartas);

    // Empty scores list — no player matches
    List<RoundScoreDTO> emptyScores = List.of();

    assertDoesNotThrow(() -> gameStateManager.applyRoundScores(PARTIDA_ID, emptyScores));

    GameState state = gameStateManager.getGameState(PARTIDA_ID);
    assertEquals(3, state.getPlayers().size(), "All players should be preserved");
    for (PlayerOnGame player : state.getPlayers()) {
      assertEquals(0, player.puntosTotales(), "All players should retain original points");
    }
  }

  private List<CardType> createCompleteCardTypes() {
    List<CardType> tipos = new ArrayList<>();

    for (Suit palo : Suit.values()) {
      for (int numero = 1; numero <= 14; numero++) {
        CardType tipo = new CardType();
        tipo.setId(palo.name() + "_" + numero);
        tipo.setCategory(CardCategory.NUMERO);
        tipo.setSuit(palo);
        tipo.setNumber(numero);
        tipos.add(tipo);
      }
    }

    for (int i = 1; i <= 5; i++) {
      CardType tipo = new CardType();
      tipo.setId("HUIDA_" + i);
      tipo.setCategory(CardCategory.HUIDA);
      tipos.add(tipo);
    }

    CardType amanteBandido = new CardType();
    CardType baronRosso = new CardType();
    CardType juliaJade = new CardType();
    CardType kikoKikez = new CardType();
    CardType rosaDelAnio = new CardType();

    amanteBandido.setId("AMANTE_BANDIDO");
    baronRosso.setId("BARON_ROSSO");
    juliaJade.setId("JULIA_JADE");
    kikoKikez.setId("KIKO_KIKEZ");
    rosaDelAnio.setId("ROSA_DEL_ANIO");

    amanteBandido.setCategory(CardCategory.LADRON);
    baronRosso.setCategory(CardCategory.LADRON);
    juliaJade.setCategory(CardCategory.LADRON);
    kikoKikez.setCategory(CardCategory.LADRON);
    rosaDelAnio.setCategory(CardCategory.LADRON);

    tipos.add(amanteBandido);
    tipos.add(baronRosso);
    tipos.add(juliaJade);
    tipos.add(kikoKikez);
    tipos.add(rosaDelAnio);

    for (int i = 1; i <= 2; i++) {
      CardType tipo = new CardType();
      tipo.setId("VIUDA_NEGRA_" + i);
      tipo.setCategory(CardCategory.VIUDA_NEGRA);
      tipos.add(tipo);
    }

    CardType tigress = new CardType();
    tigress.setId("GATA_LADRONA");
    tigress.setCategory(CardCategory.GATA_LADRONA);
    tipos.add(tigress);

    CardType skullKing = new CardType();
    skullKing.setId("REY_LADRON");
    skullKing.setCategory(CardCategory.REY_LADRON);
    tipos.add(skullKing);

    return tipos;
  }
}
