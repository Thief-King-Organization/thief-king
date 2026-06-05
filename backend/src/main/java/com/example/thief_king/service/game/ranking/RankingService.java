package com.example.thief_king.service.game.ranking;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.dto.game.FinalRankingDTO;
import com.example.thief_king.model.dto.game.RankingAchievementDTO;
import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameRoundResult;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.repository.GameRoundResultRepository;
import com.example.thief_king.repository.ParticipacionRepository;
import com.example.thief_king.repository.PlayerRepository;

@Service
public class RankingService {
  private static final String PARTIDA_NO_ENCONTRADA = "Partida no encontrada";

  private final GameRepository gameRepository;
  private final GameRoundResultRepository gameRoundResultRepository;
  private final PlayerRepository playerRepository;
  private final ParticipacionRepository participacionRepository;

  public RankingService(GameRepository gameRepository, GameRoundResultRepository gameRoundResultRepository,
    PlayerRepository playerRepository, ParticipacionRepository participacionRepository) {
      this.gameRepository = gameRepository;
      this.gameRoundResultRepository = gameRoundResultRepository;
      this.playerRepository = playerRepository;
      this.participacionRepository = participacionRepository;
  }

  @Transactional
  public void saveRoundResults(Game game, GameState gameState, Round round, List<RoundScoreDTO> roundScores) {
    gameRoundResultRepository.deleteByGameIdAndRoundNumber(game.getId(), round.getRoundNumber());

    List<GameRoundResult> results = new ArrayList<>();

    // Active players from round scores
    for (RoundScoreDTO score : roundScores) {
      results.add(toEntity(game, gameState, round, score));
    }

    // Inactive players — create entries with leftGame=true
    Set<Integer> inactiveIds = gameState.getInactivePlayerIds();
    for (Integer inactiveIdx : inactiveIds) {
      if (inactiveIdx < 0 || inactiveIdx >= gameState.getPlayers().size()) continue;
      PlayerOnGame pog = gameState.getPlayers().get(inactiveIdx);
      Player player = playerRepository.getReferenceById(pog.jugadorId());

      results.add(GameRoundResult.builder()
          .game(game)
          .player(player)
          .roundNumber(round.getRoundNumber())
          .alias(pog.alias())
          .bet(0)
          .wonTricks(0)
          .roundBasePoints(0)
          .trickBonusPoints(0)
          .roundTotalPoints(0)
          .accumulatedScore(pog.puntosTotales() != null ? pog.puntosTotales() : 0)
          .isWinner(false)
          .leftGame(true)
          .build());
    }

    gameRoundResultRepository.saveAllAndFlush(results);
  }

  @Transactional(readOnly = true)
  public FinalRankingDTO getFinalRanking(String email, Long gameId) {
    Game game = gameRepository.findById(gameId)
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (!participacionRepository.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    List<GameRoundResult> allResults = gameRoundResultRepository.findAllByGameIdOrderByRoundNumberAsc(gameId);

    if (allResults.isEmpty()) {
      return new FinalRankingDTO(game.getId(), List.of(), 0, List.of());
    }

    Integer lastRoundNumber = allResults.stream()
        .map(GameRoundResult::getRoundNumber)
        .max(Integer::compareTo)
        .orElse(0);

    List<RoundScoreDTO> finalScores = allResults.stream()
        .filter(result -> result.getRoundNumber().equals(lastRoundNumber))
        .map(this::toRoundScoreDTO)
        .sorted(
            Comparator.comparing(RoundScoreDTO::leftGame)
                .thenComparing(Comparator.comparing(RoundScoreDTO::accumulatedScore,
                    Comparator.nullsLast(Comparator.reverseOrder())))
        )
        .toList();

    List<RankingAchievementDTO> achievements = buildAchievements(allResults);

    return new FinalRankingDTO(
        game.getId(),
        finalScores,
        lastRoundNumber,
        achievements
    );
  }

  private GameRoundResult toEntity(Game game, GameState gameState, Round round, RoundScoreDTO score) {
    PlayerOnGame playerOnGame = gameState.getPlayers().stream()
        .filter(player -> player.alias().equals(score.alias()))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "No se encontró el jugador del resultado"
        ));

    Player player = playerRepository.getReferenceById(playerOnGame.jugadorId());

    return GameRoundResult.builder()
        .game(game)
        .player(player)
        .roundNumber(round.getRoundNumber())
        .alias(score.alias())
        .bet(score.bet())
        .wonTricks(score.wonTricks())
        .roundBasePoints(score.roundBasePoints())
        .trickBonusPoints(score.trickBonusPoints())
        .roundTotalPoints(score.roundTotalPoints())
        .accumulatedScore(score.accumulatedScore())
        .isWinner(score.isWinner())
        .build();
  }

  private RoundScoreDTO toRoundScoreDTO(GameRoundResult result) {
    return new RoundScoreDTO(
        result.getAlias(),
        result.getBet(),
        result.getWonTricks(),
        result.getRoundBasePoints(),
        result.getTrickBonusPoints(),
        result.getRoundTotalPoints(),
        result.getAccumulatedScore(),
        result.getIsWinner(),
        result.getLeftGame()
    );
  }

  public List<RankingAchievementDTO> buildAchievements(List<GameRoundResult> allResults) {
    RankingAchievementDTO mostTricks = buildMostTricksAchievement(allResults);
    RankingAchievementDTO biggestBonus = buildBiggestBonusAchievement(allResults);
    RankingAchievementDTO worstRound = buildWorstRoundAchievement(allResults);

    return List.of(mostTricks, biggestBonus, worstRound);
  }

  private RankingAchievementDTO buildMostTricksAchievement(List<GameRoundResult> allResults) {
    return allResults.stream()
        .collect(Collectors.groupingBy(
            GameRoundResult::getAlias,
            Collectors.summingInt(GameRoundResult::getWonTricks)
        ))
        .entrySet()
        .stream()
        .max(Map.Entry.comparingByValue())
        .map(entry -> new RankingAchievementDTO(
            "Maestro de bazas",
            entry.getKey(),
            entry.getValue(),
            "bazas ganadas"
        ))
        .orElse(new RankingAchievementDTO("Maestro de bazas", "—", 0, "bazas ganadas"));
  }

  private RankingAchievementDTO buildBiggestBonusAchievement(List<GameRoundResult> allResults) {
    return allResults.stream()
        .collect(Collectors.groupingBy(
            GameRoundResult::getAlias,
            Collectors.summingInt(GameRoundResult::getTrickBonusPoints)
        ))
        .entrySet()
        .stream()
        .max(Map.Entry.comparingByValue())
        .map(entry -> new RankingAchievementDTO(
            "Mayor botín",
            entry.getKey(),
            entry.getValue(),
            "pts bonus"
        ))
        .orElse(new RankingAchievementDTO("Mayor botín", "—", 0, "pts bonus"));
  }

  private RankingAchievementDTO buildWorstRoundAchievement(List<GameRoundResult> allResults) {
    return allResults.stream()
        .min(Comparator.comparing(GameRoundResult::getRoundTotalPoints))
        .map(result -> new RankingAchievementDTO(
            "Rey del desastre",
            result.getAlias(),
            result.getRoundTotalPoints(),
            "pts en ronda " + result.getRoundNumber()
        ))
        .orElse(new RankingAchievementDTO("Rey del desastre", "—", 0, "pts"));
  }
}
