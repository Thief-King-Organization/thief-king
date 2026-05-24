package com.example.thief_king.service.player.stats;

import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.PlayerStatsDTO;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.PlayerRepository;
import com.example.thief_king.repository.PlayerStatsRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PlayerStatsService {

    private final PlayerRepository playerRepository;
    private final PlayerStatsRepository playerStatsRepository;
    private final PlayerAchievementService playerAchievementService;

    public PlayerStatsDTO getStats(String email) {
        Player player = playerRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Jugador no encontrado"));

        Integer gamesPlayed = playerStatsRepository.countByPlayerId(player.getId());
        Integer wins = playerStatsRepository.countByPlayerIdAndRanking(player.getId(), 1);
        Integer podiums = playerStatsRepository.countPodiumsByPlayerId(player.getId());

        double winRate = gamesPlayed == 0 ? 0 : (wins * 100.0) / gamesPlayed;

        int bestScore = playerStatsRepository.findTopByPlayerIdOrderByFinalScoreDesc(player.getId())
          .map(GameResult::getFinalScore)
          .orElse(0);

        double averageScore = Optional.ofNullable(playerStatsRepository
          .findAverageScoreByPlayerId(player.getId()))
          .orElse(0.0);

        return new PlayerStatsDTO(
                gamesPlayed,
                wins,
                winRate,
                bestScore,
                averageScore,
                podiums,
                playerAchievementService.buildAchievements(gamesPlayed, wins, bestScore, winRate, podiums)
        );
    }
    
}
