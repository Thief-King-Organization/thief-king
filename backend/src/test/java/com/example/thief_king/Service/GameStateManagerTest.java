package com.example.thief_king.service;

import com.example.thief_king.model.entity.partida.EstadoJuego;
import com.example.thief_king.model.entity.partida.TipoCarta;
import com.example.thief_king.model.entity.records.JugadorEnPartida;
import com.example.thief_king.model.enums.CategoriaCarta;
import com.example.thief_king.model.enums.FaseRonda;
import com.example.thief_king.model.enums.Palo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GameStateManagerTest {

  private GameStateManager gameStateManager;
  private List<TipoCarta> tipoCartas;
  private List<JugadorEnPartida> jugadores;

  private static final Long PARTIDA_ID = 1L;

  @BeforeEach
  void setUp() {
    gameStateManager = new GameStateManager();
    tipoCartas = crearTipoCartasCompletas();
    jugadores = List.of(
        new JugadorEnPartida(1, "Player1", 0),
        new JugadorEnPartida(2, "Player2", 0),
        new JugadorEnPartida(3, "Player3", 0));
  }

  @Test
  void crearJuegoCreaEstadoConJugadoresCorrectos() {
    EstadoJuego estado = gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);

    assertNotNull(estado);
    assertEquals(PARTIDA_ID, estado.getPartidaId());
    assertEquals(3, estado.getJugadores().size());
    assertEquals(1, estado.getNumeroRonda());
  }

  @Test
  void crearJuegoRepartaUnaCartaPorJugadorEnRonda1() {
    EstadoJuego estado = gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);

    assertEquals(3, estado.getRondaActual().getManos().size());
    for (var mano : estado.getRondaActual().getManos()) {
      assertEquals(1, mano.getCartas().size(), "Round 1 should deal exactly 1 card per player");
    }
  }

  @Test
  void crearJuegoCartasRepartidasSonUnicas() {
    EstadoJuego estado = gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);

    Set<Integer> cartasRepartidas = new HashSet<>();
    for (var mano : estado.getRondaActual().getManos()) {
      for (var carta : mano.getCartas()) {
        assertTrue(cartasRepartidas.add(carta.getId()),
            "Card should not appear in multiple hands: " + carta.getId());
      }
    }
    assertEquals(3, cartasRepartidas.size());
  }

  @Test
  void crearJuegoMazoTieneCartasRestantesCorrectas() {
    EstadoJuego estado = gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);

    assertEquals(67, estado.getMazo().cartasRestantes());
  }

  @Test
  void crearJuegoFaseEsApuestas() {
    EstadoJuego estado = gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);

    assertEquals(FaseRonda.APUESTAS, estado.getRondaActual().getFase());
  }

  @Test
  void obtenerJuegoDevuelveEstadoCreado() {
    gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);

    EstadoJuego retrieved = gameStateManager.obtenerJuego(PARTIDA_ID);
    assertNotNull(retrieved);
    assertEquals(PARTIDA_ID, retrieved.getPartidaId());
  }

  @Test
  void obtenerJuegoDevuelveNullSiNoExiste() {
    assertNull(gameStateManager.obtenerJuego(999L));
  }

  @Test
  void eliminarJuegoEliminaElEstado() {
    gameStateManager.crearJuego(PARTIDA_ID, jugadores, tipoCartas);
    assertNotNull(gameStateManager.obtenerJuego(PARTIDA_ID));

    gameStateManager.eliminarJuego(PARTIDA_ID);
    assertNull(gameStateManager.obtenerJuego(PARTIDA_ID));
  }

  private List<TipoCarta> crearTipoCartasCompletas() {
    List<TipoCarta> tipos = new ArrayList<>();

    for (Palo palo : Palo.values()) {
      for (int numero = 1; numero <= 14; numero++) {
        TipoCarta tipo = new TipoCarta();
        tipo.setId(palo.name() + "_" + numero);
        tipo.setCategoria(CategoriaCarta.NUMERO);
        tipo.setPalo(palo);
        tipo.setNumero(numero);
        tipos.add(tipo);
      }
    }

    for (int i = 1; i <= 5; i++) {
      TipoCarta tipo = new TipoCarta();
      tipo.setId("HUIDA_" + i);
      tipo.setCategoria(CategoriaCarta.HUIDA);
      tipos.add(tipo);
    }

    TipoCarta amanteBandido = new TipoCarta();
    TipoCarta baronRosso = new TipoCarta();
    TipoCarta juliaJade = new TipoCarta();
    TipoCarta kikoKikez = new TipoCarta();
    TipoCarta rosaDelAnio = new TipoCarta();

    amanteBandido.setId("AMANTE_BANDIDO");
    baronRosso.setId("BARON_ROSSO");
    juliaJade.setId("JULIA_JADE");
    kikoKikez.setId("KIKO_KIKEZ");
    rosaDelAnio.setId("ROSA_DEL_ANIO");

    amanteBandido.setCategoria(CategoriaCarta.LADRON);
    baronRosso.setCategoria(CategoriaCarta.LADRON);
    juliaJade.setCategoria(CategoriaCarta.LADRON);
    kikoKikez.setCategoria(CategoriaCarta.LADRON);
    rosaDelAnio.setCategoria(CategoriaCarta.LADRON);

    tipos.add(amanteBandido);
    tipos.add(baronRosso);
    tipos.add(juliaJade);
    tipos.add(kikoKikez);
    tipos.add(rosaDelAnio);

    for (int i = 1; i <= 2; i++) {
      TipoCarta tipo = new TipoCarta();
      tipo.setId("VIUDA_NEGRA_" + i);
      tipo.setCategoria(CategoriaCarta.VIUDA_NEGRA);
      tipos.add(tipo);
    }

    TipoCarta tigress = new TipoCarta();
    tigress.setId("GATA_LADRONA");
    tigress.setCategoria(CategoriaCarta.GATA_LADRONA);
    tipos.add(tigress);

    TipoCarta skullKing = new TipoCarta();
    skullKing.setId("REY_LADRON");
    skullKing.setCategoria(CategoriaCarta.REY_LADRON);
    tipos.add(skullKing);

    return tipos;
  }
}
