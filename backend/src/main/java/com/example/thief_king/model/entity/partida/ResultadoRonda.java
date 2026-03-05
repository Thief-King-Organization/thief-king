package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.lobby.Participacion;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoRonda {
  private Integer bazasGanadas;
  private Integer puntosGanados;
  private Integer bonus;

  private Participacion participacion;
}
