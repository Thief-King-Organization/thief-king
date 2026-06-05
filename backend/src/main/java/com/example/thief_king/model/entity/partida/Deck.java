package com.example.thief_king.model.entity.partida;

import lombok.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Deck {
  private List<Card> cards;

  public static Deck crearMazoCompleto(List<CardType> tipoCartas) {
    AtomicInteger idCounter = new AtomicInteger(1);
    List<Card> cartas = new ArrayList<>();
    for (CardType tipo : tipoCartas) {
      cartas.add(Card.builder()
          .id(idCounter.getAndIncrement())
          .cardType(tipo)
          .build());
    }
    Deck mazo = new Deck();
    mazo.setCards(cartas);
    mazo.barajar();
    return mazo;
  }

  public void addCards(List<Card> returnedCards) {
    cards.addAll(returnedCards);
    barajar();
  }

  public void barajar() {
    Collections.shuffle(cards);
  }

  public Card robar() {
    if (cards.isEmpty()) {
      throw new IllegalStateException("El mazo está vacío");
    }
    return cards.remove(cards.size() - 1);
  }

  public int cartasRestantes() {
    return cards.size();
  }
}
