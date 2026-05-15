package com.example.thief_king.model.dto.game;

public record CardDTO(
  Integer id,
  String typeId,
  String category,
  String suit,
  Integer number,
  String description
) {}
