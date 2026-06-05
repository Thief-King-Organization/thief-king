package com.example.thief_king.model.dto.game;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public record BetDTO(
  @NotNull(message = "Debes especificar la apuesta.")
  @PositiveOrZero(message = "La apuesta debe ser un número positivo.") 
  Integer bet
) {}
