package com.example.thief_king.service.game.result;

import com.example.thief_king.model.dto.game.GameHistoryDTO;
import com.example.thief_king.model.dto.game.PlayerResultDTO;
import com.example.thief_king.model.entity.partida.GameResult;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class GameResultMapper {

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

        return new GameHistoryDTO(
                first.getGame().getId(),
                first.getEndDate(),
                scoringMethod,
                currentPlayerResult.getRanking(),
                currentPlayerResult.getFinalScore(),
                participants
        );
    }

    public GameHistoryDTO toSingleGameHistoryDTO(List<GameResult> gameResults, Integer currentPlayerId) {
        if (gameResults == null || gameResults.isEmpty()) {
            return null;
        }

        return toGameHistoryDTO(gameResults, currentPlayerId);
    }
}