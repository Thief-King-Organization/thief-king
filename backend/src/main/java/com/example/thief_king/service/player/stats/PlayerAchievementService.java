package com.example.thief_king.service.player.stats;

import java.util.List;

import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.AchievementDTO;

@Service
public class PlayerAchievementService {

    public List<AchievementDTO> buildAchievements(
            int gamesPlayed,
            int wins,
            int bestScore,
            double winRate,
            int podiums
    ) {
        return List.of(
                new AchievementDTO(
                        "FIRST_GAME",
                        "Primer golpe",
                        "Juega tu primera partida",
                        "scroll",
                        gamesPlayed >= 1
                ),

                new AchievementDTO(
                        "FIRST_WIN",
                        "Primer botín",
                        "Gana tu primera partida",
                        "crown",
                        wins >= 1
                ),

                new AchievementDTO(
                        "VETERAN_THIEF",
                        "Ladrón veterano",
                        "Juega 10 partidas",
                        "dagger",
                        gamesPlayed >= 10
                ),

                new AchievementDTO(
                        "HIGH_SCORE",
                        "Gran saqueador",
                        "Consigue al menos 200 puntos en una partida",
                        "coins",
                        bestScore >= 200
                ),

                new AchievementDTO(
                        "PODIUM_HUNTER",
                        "Cazador de podios",
                        "Consigue 3 podios",
                        "trophy",
                        podiums >= 3
                ),

                new AchievementDTO(
                        "DOMINANT_THIEF",
                        "Ladrón dominante",
                        "Alcanza un porcentaje de victorias del 70%",
                        "mask",
                        gamesPlayed >= 5 && winRate >= 70.0
                )
        );
    }
}