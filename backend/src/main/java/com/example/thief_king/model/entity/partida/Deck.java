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

  public static Deck createFullDeck(List<CardType> tipoCartas) {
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
    mazo.shuffle();
    return mazo;
  }

  public void shuffle() {
    Collections.shuffle(cards);
  }

  public Card draw() {
    if (cards.isEmpty()) {
      throw new IllegalStateException("El mazo está vacío");
    }
    return cards.remove(cards.size() - 1);
  }

  public int remainingCards() {
    return cards.size();
  }
}
