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

  public static Deck createFullDeck(List<CardType> cardTypes) {
    AtomicInteger idCounter = new AtomicInteger(1);
    List<Card> cards = new ArrayList<>();
    for (CardType cardType : cardTypes) {
      cards.add(Card.builder()
          .id(idCounter.getAndIncrement())
          .cardType(cardType)
          .build());
    }
    Deck deck = new Deck();
    deck.setCards(cards);
    deck.shuffle();
    return deck;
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
