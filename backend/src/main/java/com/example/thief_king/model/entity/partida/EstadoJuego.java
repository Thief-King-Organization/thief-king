package com.example.thief_king.model.entity.partida;

import java.util.List;

import com.example.thief_king.model.entity.records.JugadorEnPartida;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EstadoJuego {
  private Long partidaId;
  private List<JugadorEnPartida> jugadores;
  private Mazo mazo;
  private Ronda rondaActual;
  private Integer numeroRonda;
}
