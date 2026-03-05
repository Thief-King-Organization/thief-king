package com.example.thief_king.model.entity.partida;

import java.util.List;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Baza {
  private Integer turno;
  private Integer lider;
  private Boolean cerrada;

  private List<Jugada> jugadas;
}
