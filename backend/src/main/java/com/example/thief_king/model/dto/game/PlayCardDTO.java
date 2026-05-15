package com.example.thief_king.model.dto.game;

import com.example.thief_king.model.enums.GataLadronaMode;

public record PlayCardDTO(
  Integer cardId,
  GataLadronaMode gataLadronaMode
) {}
