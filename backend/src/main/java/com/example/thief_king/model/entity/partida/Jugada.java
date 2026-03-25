package com.example.thief_king.model.entity.partida;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Jugada {
  private Integer orden;
  private Carta cartaJugada;
  private Integer jugadorIndex;
}
