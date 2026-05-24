package com.example.thief_king.model.dto;

import java.util.List;

public record PlayerStatsDTO(
  Integer gamesPlayed,
  Integer gamesWon,
  double winRate,
  Integer bestScore,
  double averageScore,
  Integer podiumsTotal,
  List<AchievementDTO> achievements
) {}
