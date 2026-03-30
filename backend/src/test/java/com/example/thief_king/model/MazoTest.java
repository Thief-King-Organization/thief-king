package com.example.thief_king.model;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Mazo;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.Suit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MazoTest {

  private List<CardType> tipoCartas;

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

    Card carta = mazo.robar();

    assertNotNull(carta);
    assertNotNull(carta.getCardType());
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
    List<Integer> idsAntes = mazo1.getCartas().stream().map(Card::getId).toList();

    boolean orderChanged = false;
    for (int i = 0; i < 10; i++) {
      mazo1.barajar();
      List<Integer> idsDespues = mazo1.getCartas().stream().map(Card::getId).toList();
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
    for (Card c : mazo.getCartas()) {
      assertTrue(ids.add(c.getId()), "Duplicate card ID found: " + c.getId());
    }
    assertEquals(70, ids.size());
  }

  private List<CardType> crearTipoCartasCompletas() {
    List<CardType> tipos = new ArrayList<>();

    for (Suit palo : Suit.values()) {
      for (int numero = 1; numero <= 14; numero++) {
        CardType tipo = new CardType();
        tipo.setId(palo.name() + "_" + numero);
        tipo.setCategory(CardCategory.NUMERO);
        tipo.setSuit(palo);
        tipo.setNumber(numero);
        tipo.setDescription(palo.name() + " " + numero);
        tipos.add(tipo);
      }
    }

    for (int i = 1; i <= 5; i++) {
      CardType tipo = new CardType();
      tipo.setId("HUIDA_" + i);
      tipo.setCategory(CardCategory.HUIDA);
      tipo.setDescription("Huida " + i);
      tipos.add(tipo);
    }

    for (int i = 1; i <= 5; i++) {
      CardType tipo = new CardType();
      tipo.setId("LADRON_" + i);
      tipo.setCategory(CardCategory.LADRON);
      tipo.setDescription("Ladrón " + i);
      tipos.add(tipo);
    }

    for (int i = 1; i <= 2; i++) {
      CardType tipo = new CardType();
      tipo.setId("VIUDA_NEGRA_" + i);
      tipo.setCategory(CardCategory.VIUDA_NEGRA);
      tipo.setDescription("Viuda Negra " + i);
      tipos.add(tipo);
    }

    CardType tigress = new CardType();
    tigress.setId("GATA_LADRONA");
    tigress.setCategory(CardCategory.GATA_LADRONA);
    tigress.setDescription("Gata Ladrona");
    tipos.add(tigress);

    CardType skullKing = new CardType();
    skullKing.setId("REY_LADRON");
    skullKing.setCategory(CardCategory.REY_LADRON);
    skullKing.setDescription("Rey Ladrón");
    tipos.add(skullKing);

    return tipos;
  }
}
