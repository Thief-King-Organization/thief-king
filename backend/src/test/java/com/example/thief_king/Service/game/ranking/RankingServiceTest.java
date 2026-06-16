package com.example.thief_king.service.game.ranking;

import com.example.thief_king.model.dto.game.FinalRankingDTO;
import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameRoundResult;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.repository.GameRoundResultRepository;
import com.example.thief_king.repository.ParticipacionRepository;
import com.example.thief_king.repository.PlayerRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RankingServiceTest {

  private static final Long GAME_ID = 100L;
  private static final String PLAYER_EMAIL = "player1@test.com";

  @Mock private GameRepository gameRepository;
  @Mock private GameRoundResultRepository gameRoundResultRepository;
  @Mock private PlayerRepository playerRepository;
  @Mock private ParticipacionRepository participacionRepository;

  private RankingService rankingService;

  @BeforeEach
  void setUp() {
    rankingService = new RankingService(
        gameRepository,
        gameRoundResultRepository,
        playerRepository,
        participacionRepository
    );
  }

  @Test
  void saveRoundResultsDeletesPreviousRoundResultsAndSavesNewResults() {
    Game game = createGame();
    Round round = createRound(2);
    GameState gameState = createGameState();
    Player player1 = createPlayer(1, "player1");
    Player player2 = createPlayer(2, "player2");

    List<RoundScoreDTO> scores = List.of(
        new RoundScoreDTO("player1", 1, 1, 20, 0, 20, 30, true, false),
        new RoundScoreDTO("player2", 0, 0, 10, 0, 10, 5, false, false)
    );

    when(playerRepository.getReferenceById(1)).thenReturn(player1);
    when(playerRepository.getReferenceById(2)).thenReturn(player2);

    rankingService.saveRoundResults(game, gameState, round, scores);

    verify(gameRoundResultRepository).deleteByGameIdAndRoundNumber(GAME_ID, 2);

    ArgumentCaptor<List<GameRoundResult>> captor = ArgumentCaptor.forClass(List.class);
    verify(gameRoundResultRepository).saveAllAndFlush(captor.capture());

    List<GameRoundResult> savedResults = captor.getValue();

    assertEquals(2, savedResults.size());

    GameRoundResult firstResult = savedResults.get(0);
    assertEquals(game, firstResult.getGame());
    assertEquals(player1, firstResult.getPlayer());
    assertEquals(2, firstResult.getRoundNumber());
    assertEquals("player1", firstResult.getAlias());
    assertEquals(1, firstResult.getBet());
    assertEquals(1, firstResult.getWonTricks());
    assertEquals(20, firstResult.getRoundBasePoints());
    assertEquals(0, firstResult.getTrickBonusPoints());
    assertEquals(20, firstResult.getRoundTotalPoints());
    assertEquals(30, firstResult.getAccumulatedScore());
    assertTrue(firstResult.getIsWinner());
  }

  @Test
  void saveRoundResultsFailsIfScorePlayerAliasDoesNotExistInGameState() {
    Game game = createGame();
    Round round = createRound(1);
    GameState gameState = createGameState();

    List<RoundScoreDTO> scores = List.of(
        new RoundScoreDTO("unknown", 1, 1, 20, 0, 20, 20, true, false)
    );

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> rankingService.saveRoundResults(game, gameState, round, scores)
    );

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    verify(gameRoundResultRepository).deleteByGameIdAndRoundNumber(GAME_ID, 1);
    verify(gameRoundResultRepository, never()).saveAll(anyList());
  }

  @Test
  void getFinalRankingFailsIfGameDoesNotExist() {
    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.empty());

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> rankingService.getFinalRanking(PLAYER_EMAIL, GAME_ID)
    );

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
  }

  @Test
  void getFinalRankingFailsIfPlayerDoesNotBelongToGame() {
    Game game = createGame();

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(participacionRepository.existsPlayerInGame(PLAYER_EMAIL, GAME_ID)).thenReturn(false);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> rankingService.getFinalRanking(PLAYER_EMAIL, GAME_ID)
    );

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    verify(gameRoundResultRepository, never()).findAllByGameIdOrderByRoundNumberAsc(anyLong());
  }

  @Test
  void getFinalRankingReturnsEmptyRankingIfThereAreNoSavedResults() {
    Game game = createGame();

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(participacionRepository.existsPlayerInGame(PLAYER_EMAIL, GAME_ID)).thenReturn(true);
    when(gameRoundResultRepository.findAllByGameIdOrderByRoundNumberAsc(GAME_ID)).thenReturn(List.of());

    FinalRankingDTO result = rankingService.getFinalRanking(PLAYER_EMAIL, GAME_ID);

    assertEquals(GAME_ID, result.gameId());
    assertEquals(0, result.totalRounds());
    assertTrue(result.finalScores().isEmpty());
    assertTrue(result.achievements().isEmpty());
  }

  @Test
  void getFinalRankingReturnsFinalScoresFromLastRoundOrderedByAccumulatedScore() {
    Game game = createGame();

    List<GameRoundResult> savedResults = List.of(
        createRoundResult(1, "player1", 1, 1, 20, 0, 20, 20, true),
        createRoundResult(1, "player2", 0, 0, 10, 0, 10, 10, false),
        createRoundResult(2, "player1", 1, 0, -10, 0, -10, 10, false),
        createRoundResult(2, "player2", 1, 1, 20, 5, 25, 35, true)
    );

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(participacionRepository.existsPlayerInGame(PLAYER_EMAIL, GAME_ID)).thenReturn(true);
    when(gameRoundResultRepository.findAllByGameIdOrderByRoundNumberAsc(GAME_ID)).thenReturn(savedResults);

    FinalRankingDTO result = rankingService.getFinalRanking(PLAYER_EMAIL, GAME_ID);

    assertEquals(GAME_ID, result.gameId());
    assertEquals(2, result.totalRounds());
    assertEquals(2, result.finalScores().size());

    assertEquals("player2", result.finalScores().get(0).alias());
    assertEquals(35, result.finalScores().get(0).accumulatedScore());

    assertEquals("player1", result.finalScores().get(1).alias());
    assertEquals(10, result.finalScores().get(1).accumulatedScore());
  }

  @Test
  void getFinalRankingReturnsAchievementsCalculatedFromAllRounds() {
    Game game = createGame();

    List<GameRoundResult> savedResults = List.of(
        createRoundResult(1, "player1", 1, 1, 20, 0, 20, 20, true),
        createRoundResult(1, "player2", 0, 0, 10, 0, 10, 10, false),
        createRoundResult(2, "player1", 1, 0, -10, 0, -10, 10, false),
        createRoundResult(2, "player2", 1, 2, 20, 15, 35, 45, true),
        createRoundResult(3, "player1", 2, 1, -20, 0, -20, -10, false),
        createRoundResult(3, "player2", 1, 1, 20, 5, 25, 70, true)
    );

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(participacionRepository.existsPlayerInGame(PLAYER_EMAIL, GAME_ID)).thenReturn(true);
    when(gameRoundResultRepository.findAllByGameIdOrderByRoundNumberAsc(GAME_ID)).thenReturn(savedResults);

    FinalRankingDTO result = rankingService.getFinalRanking(PLAYER_EMAIL, GAME_ID);

    assertEquals(3, result.achievements().size());

    assertEquals("Maestro de bazas", result.achievements().get(0).title());
    assertEquals("player2", result.achievements().get(0).alias());
    assertEquals(3, result.achievements().get(0).value());
    assertEquals("bazas ganadas", result.achievements().get(0).description());

    assertEquals("Mayor botín", result.achievements().get(1).title());
    assertEquals("player2", result.achievements().get(1).alias());
    assertEquals(20, result.achievements().get(1).value());
    assertEquals("pts bonus", result.achievements().get(1).description());

    assertEquals("Rey del desastre", result.achievements().get(2).title());
    assertEquals("player1", result.achievements().get(2).alias());
    assertEquals(-20, result.achievements().get(2).value());
    assertEquals("pts en ronda 3", result.achievements().get(2).description());
  }

  private Game createGame() {
    return Game.builder()
        .id(GAME_ID)
        .estado(GameStateEnum.EN_CURSO)
        .esPrivada(false)
        .maxJugadores(2)
        .fechaCreacion(LocalDateTime.now())
        .build();
  }

  private Round createRound(Integer roundNumber) {
    return Round.builder()
        .roundNumber(roundNumber)
        .build();
  }

  private GameState createGameState() {
    return GameState.builder()
        .gameId(GAME_ID)
        .players(List.of(
            new PlayerOnGame(1, "player1", 0),
            new PlayerOnGame(2, "player2", 0)
        ))
        .build();
  }

  private Player createPlayer(Integer id, String alias) {
    return new Player(id, "Nombre", "Apellidos", alias + "@test.com", "password", alias);
  }

  private GameRoundResult createRoundResult(
      Integer roundNumber,
      String alias,
      Integer bet,
      Integer wonTricks,
      Integer roundBasePoints,
      Integer trickBonusPoints,
      Integer roundTotalPoints,
      Integer accumulatedScore,
      Boolean isWinner
  ) {
    return GameRoundResult.builder()
        .game(createGame())
        .player(createPlayer(alias.equals("player1") ? 1 : 2, alias))
        .roundNumber(roundNumber)
        .alias(alias)
        .bet(bet)
        .wonTricks(wonTricks)
        .roundBasePoints(roundBasePoints)
        .trickBonusPoints(trickBonusPoints)
        .roundTotalPoints(roundTotalPoints)
        .accumulatedScore(accumulatedScore)
        .isWinner(isWinner)
        .build();
  }
}