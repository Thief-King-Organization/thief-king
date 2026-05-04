package com.example.thief_king.model.dto;

import com.example.thief_king.model.enums.ScoringMethod;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CrearPartidaDTO(
        @NotNull(message = "Debes especificar el número máximo de jugadores.") @Min(value = 2, message = "El mínimo de jugadores es 2.") @Max(value = 8, message = "El máximo de jugadores es 8.") Integer maxJugadores,

        @NotNull(message = "Debes especificar si la partida es privada.") Boolean esPrivada,

        ScoringMethod scoringMethod) {

  public CrearPartidaDTO(Integer maxJugadores, Boolean esPrivada) {
    this(maxJugadores, esPrivada, ScoringMethod.CLASSIC);
  }
}