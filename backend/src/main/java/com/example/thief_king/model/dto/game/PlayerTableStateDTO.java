package com.example.thief_king.model.dto.game;

public record PlayerTableStateDTO(
    Integer jugadorId,
    String alias,
    Integer jugadorIndex,
    Integer cartasRestantes,
    Integer bazasGanadas,
    Integer apuesta,
    Boolean esYo,
    Boolean esTurno,
    CardDTO cartaEnMesa,
    Boolean inactive
) {}
