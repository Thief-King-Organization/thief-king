package com.example.thief_king.model.dto;

/**
 * DTO para la creación de una nueva partida via API.
 */

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record CrearPartidaDTO(
        @NotNull(message = "Debes especificar el número máximo de jugadores.") @Min(value = 2, message = "El mínimo de jugadores es 2.") @Max(value = 8, message = "El máximo de jugadores es 8.") Integer numJugadores,

        @NotNull(message = "Debes especificar si la partida es privada.") Boolean esPrivada) {
}