package com.example.thief_king.model;

import com.example.thief_king.model.entity.partida.Carta;
import com.example.thief_king.model.entity.partida.Mazo;
import com.example.thief_king.model.entity.partida.TipoCarta;
import com.example.thief_king.model.enums.CategoriaCarta;
import com.example.thief_king.model.enums.Palo;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MazoTest {

  private List<TipoCarta> tipoCartas;

  @BeforeEach
  void setUp() {
    tipoCartas = crearTipoCartasCompletas();
  }

  @Test
  void mazoCompletoTiene70Cartas() {
    Mazo mazo = Mazo.crearMazoCompleto(tipoCartas);
    assertEquals(70, mazo.cartasRestantes());
  }

  @Test
  void robarReduceCartasEnUno() {
    Mazo mazo = Mazo.crearMazoCompleto(tipoCartas);
    int antes = mazo.cartasRestantes();

    Carta carta = mazo.robar();

    assertNotNull(carta);
    assertNotNull(carta.getTipoCarta());
    assertEquals(antes - 1, mazo.cartasRestantes());
  }

  @Test
  void robarDeMazoVacioLanzaExcepcion() {
    Mazo mazo = Mazo.builder().cartas(new ArrayList<>()).build();

    assertThrows(IllegalStateException.class, mazo::robar);
  }

  @Test
  void barajarCambiaOrden() {
    Mazo mazo1 = Mazo.crearMazoCompleto(tipoCartas);
    List<Integer> idsAntes = mazo1.getCartas().stream().map(Carta::getId).toList();

    boolean orderChanged = false;
    for (int i = 0; i < 10; i++) {
      mazo1.barajar();
      List<Integer> idsDespues = mazo1.getCartas().stream().map(Carta::getId).toList();
      if (!idsAntes.equals(idsDespues)) {
        orderChanged = true;
        break;
      }
    }
    assertTrue(orderChanged, "After multiple shuffles, deck order should have changed");
  }

  @Test
  void todasLasCartasTienenIdUnico() {
    Mazo mazo = Mazo.crearMazoCompleto(tipoCartas);
    Set<Integer> ids = new HashSet<>();
    for (Carta c : mazo.getCartas()) {
      assertTrue(ids.add(c.getId()), "Duplicate card ID found: " + c.getId());
    }
    assertEquals(70, ids.size());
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
        tipo.setDescripcion(palo.name() + " " + numero);
        tipos.add(tipo);
      }
    }

    for (int i = 1; i <= 5; i++) {
      TipoCarta tipo = new TipoCarta();
      tipo.setId("HUIDA_" + i);
      tipo.setCategoria(CategoriaCarta.HUIDA);
      tipo.setDescripcion("Huida " + i);
      tipos.add(tipo);
    }

    for (int i = 1; i <= 5; i++) {
      TipoCarta tipo = new TipoCarta();
      tipo.setId("LADRON_" + i);
      tipo.setCategoria(CategoriaCarta.LADRON);
      tipo.setDescripcion("Ladrón " + i);
      tipos.add(tipo);
    }

    for (int i = 1; i <= 2; i++) {
      TipoCarta tipo = new TipoCarta();
      tipo.setId("VIUDA_NEGRA_" + i);
      tipo.setCategoria(CategoriaCarta.VIUDA_NEGRA);
      tipo.setDescripcion("Viuda Negra " + i);
      tipos.add(tipo);
    }

    TipoCarta tigress = new TipoCarta();
    tigress.setId("GATA_LADRONA");
    tigress.setCategoria(CategoriaCarta.GATA_LADRONA);
    tigress.setDescripcion("Gata Ladrona");
    tipos.add(tigress);

    TipoCarta skullKing = new TipoCarta();
    skullKing.setId("REY_LADRON");
    skullKing.setCategoria(CategoriaCarta.REY_LADRON);
    skullKing.setDescripcion("Rey Ladrón");
    tipos.add(skullKing);

    return tipos;
  }
}
