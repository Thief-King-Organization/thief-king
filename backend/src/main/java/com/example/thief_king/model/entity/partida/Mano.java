package com.example.thief_king.model.entity.partida;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Mano {
  private Integer jugadorIndex;
  private List<Carta> cartas;
}
