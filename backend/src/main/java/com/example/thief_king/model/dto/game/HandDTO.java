package com.example.thief_king.model.dto.game;

import java.util.List;

public record HandDTO(Long gameId, Integer ronda, List<CardDTO> cartas) {}
