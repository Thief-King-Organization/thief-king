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
  private List<Carta> cartas;

  public static Mazo crearMazoCompleto(List<TipoCarta> tipoCartas) {
    AtomicInteger idCounter = new AtomicInteger(1);
    List<Carta> cartas = new ArrayList<>();
    for (TipoCarta tipo : tipoCartas) {
      cartas.add(Carta.builder()
          .id(idCounter.getAndIncrement())
          .tipoCarta(tipo)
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

  public Carta robar() {
    if (cartas.isEmpty()) {
      throw new IllegalStateException("El mazo está vacío");
    }
    return cartas.remove(cartas.size() - 1);
  }

  public int cartasRestantes() {
    return cartas.size();
  }
}
