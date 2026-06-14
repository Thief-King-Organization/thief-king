package com.example.thief_king.service.game.result;

import com.example.thief_king.model.dto.game.GameHistoryDTO;
import com.example.thief_king.model.dto.game.PlayerResultDTO;
import com.example.thief_king.model.dto.game.RankingAchievementDTO;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.partida.GameRoundResult;
import com.example.thief_king.repository.GameRoundResultRepository;
import com.example.thief_king.service.game.ranking.RankingService;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class GameResultMapper {

  private final GameRoundResultRepository gameRoundResultRepository;
  private final RankingService rankingService;

  public GameResultMapper(
          GameRoundResultRepository gameRoundResultRepository,
          RankingService rankingService
  ) {
      this.gameRoundResultRepository = gameRoundResultRepository;
      this.rankingService = rankingService;
  }

    public List<GameHistoryDTO> toHistoryDTOs(List<GameResult> results, Integer currentPlayerId) {
        return results.stream()
                .collect(Collectors.groupingBy(r -> r.getGame().getId()))
                .values()
                .stream()
                .map(gameResults -> toGameHistoryDTO(gameResults, currentPlayerId))
                .sorted(Comparator.comparing(GameHistoryDTO::endDate).reversed())
                .toList();
    }

    private GameHistoryDTO toGameHistoryDTO(List<GameResult> gameResults, Integer currentPlayerId) {
        GameResult first = gameResults.get(0);

        String scoringMethod = first.getGame().getScoringMethod() != null
                ? first.getGame().getScoringMethod().name()
                : "CLASSIC";

        GameResult currentPlayerResult = gameResults.stream()
                .filter(r -> r.getPlayer().getId().equals(currentPlayerId))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "No se ha encontrado el resultado del jugador actual en la partida "
                                + first.getGame().getId()
                ));

        List<PlayerResultDTO> participants = gameResults.stream()
                .map(r -> new PlayerResultDTO(
                        r.getPlayer().getAlias(),
                        r.getRanking(),
                        r.getFinalScore()
                ))
                .sorted(Comparator.comparingInt(PlayerResultDTO::ranking))
                .toList();
        
        List<GameRoundResult> roundResults = gameRoundResultRepository
                .findAllByGameIdOrderByRoundNumberAsc(first.getGame().getId());

        List<RankingAchievementDTO> achievements = rankingService.buildAchievements(roundResults);
        
        return new GameHistoryDTO(
                first.getGame().getId(),
                first.getEndDate(),
                scoringMethod,
                first.getGame().getNumRondas(),
                currentPlayerResult.getRanking(),
                currentPlayerResult.getFinalScore(),
                participants,
                achievements
        );
    }

    public GameHistoryDTO toSingleGameHistoryDTO(List<GameResult> gameResults, Integer currentPlayerId) {
        if (gameResults == null || gameResults.isEmpty()) {
            return null;
        }

        return toGameHistoryDTO(gameResults, currentPlayerId);
    }
}