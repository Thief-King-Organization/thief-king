package com.example.thief_king.model.dto.game;

import java.time.LocalDateTime;
import java.util.List;

public record GameHistoryDTO(
        Long gameId,
        LocalDateTime endDate,
        String scoringMethod,
        Integer numRounds,
        Integer myRanking,
        Integer myScore,
        List<PlayerResultDTO> participants,
        List<RankingAchievementDTO> achievements
) {
}
