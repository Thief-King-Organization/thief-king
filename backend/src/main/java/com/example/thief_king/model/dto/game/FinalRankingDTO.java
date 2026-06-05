package com.example.thief_king.model.dto.game;

import java.util.List;

public record FinalRankingDTO(
  Long gameId, 
  List<RoundScoreDTO> finalScores, 
  Integer totalRounds, 
  List<RankingAchievementDTO> achievements
) {}
