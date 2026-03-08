package com.example.thief_king.model.dto.game;

public record CardDTO(
  Integer id,
  String tipoId,
  String categoria,
  String palo,
  Integer numero,
  String descripcion
) {}
