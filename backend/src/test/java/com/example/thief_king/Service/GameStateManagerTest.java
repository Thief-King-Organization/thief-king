package com.example.thief_king.service;

import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.Suit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class GameStateManagerTest {

  private GameStateManager gameStateManager;
  private List<CardType> cardTypes;
  private List<PlayerOnGame> players;

  private static final Long PARTIDA_ID = 1L;

  @BeforeEach
  void setUp() {
    gameStateManager = new GameStateManager();
    cardTypes = crearTipoCartasCompletas();
    players = List.of(
        new PlayerOnGame(1, "Player1", 0),
        new PlayerOnGame(2, "Player2", 0),
        new PlayerOnGame(3, "Player3", 0));
  }

  @Test
  void crearJuegoCreaEstadoConJugadoresCorrectos() {
    GameState state = gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);

    assertNotNull(state);
    assertEquals(PARTIDA_ID, state.getGameId());
    assertEquals(3, state.getPlayers().size());
    assertEquals(1, state.getRoundNumber());
  }

  @Test
  void crearJuegoRepartaUnaCartaPorJugadorEnRonda1() {
    GameState state = gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);

    assertEquals(3, state.getCurrentRound().getHands().size());
    for (var hand : state.getCurrentRound().getHands()) {
      assertEquals(1, hand.getCards().size(), "Round 1 should deal exactly 1 card per player");
    }
  }

  @Test
  void crearJuegoCartasRepartidasSonUnicas() {
    GameState state = gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);

    Set<Integer> cartasRepartidas = new HashSet<>();
    for (var hand : state.getCurrentRound().getHands()) {
      for (var carta : hand.getCards()) {
        assertTrue(cartasRepartidas.add(carta.getId()),
            "Card should not appear in multiple hands: " + carta.getId());
      }
    }
    assertEquals(3, cartasRepartidas.size());
  }

  @Test
  void crearJuegoMazoTieneCartasRestantesCorrectas() {
    GameState state = gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);

    assertEquals(67, state.getDeck().cartasRestantes());
  }

  @Test
  void crearJuegoFaseEsApuestas() {
    GameState state = gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);

    assertEquals(RoundPhase.BETS, state.getCurrentRound().getRoundPhase());
  }

  @Test
  void obtenerJuegoDevuelveEstadoCreado() {
    gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);

    GameState retrieved = gameStateManager.getGame(PARTIDA_ID);
    assertNotNull(retrieved);
    assertEquals(PARTIDA_ID, retrieved.getGameId());
  }

  @Test
  void obtenerJuegoDevuelveNullSiNoExiste() {
    assertThrows(ResponseStatusException.class, () -> gameStateManager.getGame(999L));
  }

  @Test
  void eliminarJuegoEliminaElEstado() {
    gameStateManager.crearJuego(PARTIDA_ID, players, cardTypes);
    assertNotNull(gameStateManager.getGame(PARTIDA_ID));

    gameStateManager.eliminarJuego(PARTIDA_ID);
    assertThrows(ResponseStatusException.class, () -> gameStateManager.getGame(PARTIDA_ID));
  }

  private List<CardType> crearTipoCartasCompletas() {
    List<CardType> tipos = new ArrayList<>();

    for (Suit suit : Suit.values()) {
      for (int number = 1; number <= 14; number++) {
        CardType type = new CardType();
        type.setId(suit.name() + "_" + number);
        type.setCategory(CardCategory.NUMERO);
        type.setSuit(suit);
        type.setNumber(number);
        tipos.add(type);
      }
    }

    for (int i = 1; i <= 5; i++) {
      CardType type = new CardType();
      type.setId("HUIDA_" + i);
      type.setCategory(CardCategory.HUIDA);
      tipos.add(type);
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
      CardType type = new CardType();
      type.setId("VIUDA_NEGRA_" + i);
      type.setCategory(CardCategory.VIUDA_NEGRA);
      tipos.add(type);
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
