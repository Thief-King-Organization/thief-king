package com.example.thief_king.model.entity.partida;

import java.util.List;
import java.util.Map;

import com.example.thief_king.model.enums.FaseRonda;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Ronda {
  private Integer numero;
  private FaseRonda fase;
  private Integer lider;
  private Integer turno;
  private Map<Integer, Integer> apuestas;
  private Baza bazaActual;
  private List<Mano> manos;
  private List<ResultadoRonda> resultados;
  private Map<Integer, Integer> bazasGanadas;
}
