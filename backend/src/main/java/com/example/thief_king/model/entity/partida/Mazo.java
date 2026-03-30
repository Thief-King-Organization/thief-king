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
public class Mazo {
  private List<Card> cartas;

  public static Mazo crearMazoCompleto(List<CardType> tipoCartas) {
    AtomicInteger idCounter = new AtomicInteger(1);
    List<Card> cartas = new ArrayList<>();
    for (CardType tipo : tipoCartas) {
      cartas.add(Card.builder()
          .id(idCounter.getAndIncrement())
          .cardType(tipo)
          .build());
    }
    Mazo mazo = new Mazo();
    mazo.setCartas(cartas);
    mazo.barajar();
    return mazo;
  }

  public void barajar() {
    Collections.shuffle(cartas);
  }

  public Card robar() {
    if (cartas.isEmpty()) {
      throw new IllegalStateException("El mazo está vacío");
    }
    return cartas.remove(cartas.size() - 1);
  }

  public int cartasRestantes() {
    return cartas.size();
  }
}
