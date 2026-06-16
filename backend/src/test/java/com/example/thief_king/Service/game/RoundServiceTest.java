package com.example.thief_king.service.game;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Deck;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.service.game.ranking.RankingService;
import com.example.thief_king.service.game.round.RoundFactory;
import com.example.thief_king.service.game.round.RoundService;
import com.example.thief_king.service.game.score.ScoreService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;
import java.util.Optional;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RoundServiceTest {

  @Mock private GameStateManager gameStateManager;
  @Mock private RoundFactory roundFactory;
  @Mock private ScoreService scoreService;
  @Mock private GameEventPublisher gameEventPublisher;
  @Mock private ScheduledExecutorService roundEventsScheduler;
  @Mock private GameRepository gameRepository;
  @Mock private RankingService rankingService;

  private RoundService roundService;

  private static final Long GAME_ID = 100L;

  @BeforeEach
  void setUp() {
    roundService = new RoundService(
        gameStateManager,
        roundFactory,
        gameEventPublisher,
        roundEventsScheduler,
        gameRepository
    );
  }

  @Test
  void advanceToNextRoundFailsIfGameNotFound() {
    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.empty());

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> roundService.advanceToNextRound(GAME_ID)
    );

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
  }

  @Test
  void advanceToNextRoundFailsIfGameIsNotInProgress() {
    Game game = createGame(GameStateEnum.FINALIZADA);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> roundService.advanceToNextRound(game)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    verify(scoreService, never()).calculateAllPlayersRoundPoints(any(), any(), any());
  }

  @Test
  void advanceToNextRoundFailsIfRoundIsNotInScorePhase() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.JUEGO);
    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> roundService.advanceToNextRound(game)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
  }

  @Test
  void advanceToNextRoundCreatesNextRoundAndPublishesRoundEvents() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);
    nextRound.setLeader(1);

    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    verify(gameStateManager).replaceCurrentRound(GAME_ID, nextRound);

    assertEquals(2, game.getRondaActual());
    assertEquals(1, game.getTurnoActual());
    verify(gameRepository).save(game);

    verify(gameEventPublisher).publishTableStateChanged(GAME_ID);
    verify(gameEventPublisher).roundPhase(GAME_ID, 2, "SHUFFLING");
    verify(roundEventsScheduler, times(2)).schedule(any(Runnable.class), anyLong(), any(TimeUnit.class));
  }

  @Test
  void advanceToNextRoundCorrectsLeaderWhenOnInactivePlayer() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);
    nextRound.setLeader(2);

    GameState gameState = createGameStateWith4Players(currentRound, Set.of(2));

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(4), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    verify(gameStateManager).replaceCurrentRound(GAME_ID, nextRound);
    assertEquals(2, game.getRondaActual());
    assertEquals(1, game.getTurnoActual());
    verify(gameRepository).save(game);
  }

  @Test
  void advanceToNextRoundKeepsLeaderWhenOnActivePlayer() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);
    nextRound.setLeader(2);

    GameState gameState = createGameStateWith4Players(currentRound, Set.of(1));

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(4), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    verify(gameStateManager).replaceCurrentRound(GAME_ID, nextRound);
    assertEquals(2, game.getRondaActual());
    assertEquals(2, game.getTurnoActual());
    verify(gameRepository).save(game);
  }

  @Test
  void advanceToNextRoundConfiguresNextRoundAsDealBeforePublishing() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.APUESTAS);
    nextRound.setLeader(1);
    nextRound.setTurn(1);

    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    assertEquals(RoundPhase.REPARTO, nextRound.getRoundPhase());
    assertNull(nextRound.getTurn());
  }

  @Test
  void advanceToNextRoundScheduledDealEventPublishesDealtAndTableState() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);

    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    ArgumentCaptor<Runnable> runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    verify(roundEventsScheduler, times(2)).schedule(runnableCaptor.capture(), anyLong(), any(TimeUnit.class));

    Runnable dealTask = runnableCaptor.getAllValues().get(0);
    dealTask.run();

    verify(gameEventPublisher).roundPhase(GAME_ID, 2, "DEALT");
    verify(gameEventPublisher, atLeast(2)).publishTableStateChanged(GAME_ID);
  }

  @Test
  void advanceToNextRoundScheduledBetEventMovesRoundToBettingAndPublishesBets() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);
    nextRound.setLeader(1);

    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    ArgumentCaptor<Runnable> runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    verify(roundEventsScheduler, times(2)).schedule(runnableCaptor.capture(), anyLong(), any(TimeUnit.class));

    Runnable betTask = runnableCaptor.getAllValues().get(1);
    betTask.run();

    assertEquals(RoundPhase.APUESTAS, nextRound.getRoundPhase());
    assertEquals(1, nextRound.getTurn());

    verify(gameEventPublisher).roundPhase(GAME_ID, 2, "BETS");
    verify(gameEventPublisher, atLeast(2)).publishTableStateChanged(GAME_ID);
  }

  @Test
  void advanceToNextRoundFinishesGameIfCurrentRoundIsLastRound() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(10, RoundPhase.PUNTUACION);
    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    roundService.advanceToNextRound(game);

    verify(gameStateManager).finishGame(game, gameState);
    verify(gameEventPublisher).roundPhase(GAME_ID, 10, "GAME_FINISHED");

    verify(roundFactory, never()).createRound(anyInt(), anyInt(), any());
    verify(gameEventPublisher, never()).roundPhase(eq(GAME_ID), anyInt(), eq("SHUFFLING"));
    verify(roundEventsScheduler, never()).schedule(any(Runnable.class), anyLong(), any(TimeUnit.class));
  }

  @Test
  void advanceToNextRoundIfStillInScoreSummaryDoesNothingIfRoundNumberChanged() {
    Round currentRound = createRound(2, RoundPhase.PUNTUACION);
    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    roundService.advanceToNextRoundIfStillInScoreSummary(GAME_ID, 1);

    verify(gameRepository, never()).findById(anyLong());
  }

  @Test
  void advanceToNextRoundIfStillInScoreSummaryDoesNothingIfRoundIsNoLongerInScorePhase() {
    Round currentRound = mock(Round.class);
    when(currentRound.getRoundNumber()).thenReturn(1);
    when(currentRound.getRoundPhase()).thenReturn(RoundPhase.APUESTAS);

    GameState gameState = mock(GameState.class);
    when(gameState.getCurrentRound()).thenReturn(currentRound);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    roundService.advanceToNextRoundIfStillInScoreSummary(GAME_ID, 1);

    verify(gameRepository, never()).findById(anyLong());
  }

  @Test
  void advanceToNextRoundIfStillInScoreSummaryAdvancesRoundWhenRoundStillMatches() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);
    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRoundIfStillInScoreSummary(GAME_ID, 1);

    verify(gameStateManager).replaceCurrentRound(GAME_ID, nextRound);
    verify(gameRepository).save(game);
  }

  // ─────────────────────────────────────────────
  // Defensive: scheduled runnables wrap errors in try/catch
  // ─────────────────────────────────────────────

  @Test
  void scheduledDealTaskDoesNotThrowWhenEventPublisherFails() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);

    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    ArgumentCaptor<Runnable> runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    verify(roundEventsScheduler, times(2)).schedule(runnableCaptor.capture(), anyLong(), any(TimeUnit.class));

    Runnable dealTask = runnableCaptor.getAllValues().get(0);

    // When event publisher throws, the scheduled task must NOT propagate the exception
    doThrow(new RuntimeException("STOMP publish failed")).when(gameEventPublisher).roundPhase(GAME_ID, 2, "DEALT");

    assertDoesNotThrow(dealTask::run, "Scheduled DEALT task must not throw even if STOMP fails");
  }

  @Test
  void scheduledBetTaskDoesNotThrowWhenEventPublisherFails() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    Round currentRound = createRound(1, RoundPhase.PUNTUACION);
    Round nextRound = createRound(2, RoundPhase.REPARTO);
    nextRound.setLeader(1);

    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(roundFactory.createRound(eq(2), eq(2), any(Deck.class))).thenReturn(nextRound);
    when(roundEventsScheduler.schedule(any(Runnable.class), anyLong(), any(TimeUnit.class))).thenReturn(null);

    roundService.advanceToNextRound(game);

    ArgumentCaptor<Runnable> runnableCaptor = ArgumentCaptor.forClass(Runnable.class);
    verify(roundEventsScheduler, times(2)).schedule(runnableCaptor.capture(), anyLong(), any(TimeUnit.class));

    Runnable betTask = runnableCaptor.getAllValues().get(1);

    doThrow(new RuntimeException("STOMP publish failed")).when(gameEventPublisher).roundPhase(GAME_ID, 2, "BETS");

    assertDoesNotThrow(betTask::run, "Scheduled BETS task must not throw even if STOMP fails");
  }

  @Test
  void advanceToNextRoundFinishesGameUsingConfiguredTotalRounds() {
    Game game = createGame(GameStateEnum.EN_CURSO);
    game.setNumRondas(2);

    Round currentRound = createRound(2, RoundPhase.PUNTUACION);
    GameState gameState = createGameState(currentRound);

    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    roundService.advanceToNextRound(game);

    verify(gameStateManager).finishGame(game, gameState);
    verify(gameEventPublisher).roundPhase(GAME_ID, 2, "GAME_FINISHED");

    verify(roundFactory, never()).createRound(anyInt(), anyInt(), any());
    verify(roundEventsScheduler, never()).schedule(any(Runnable.class), anyLong(), any(TimeUnit.class));
  }

  private Game createGame(GameStateEnum state) {
    Game game = Game.builder()
        .estado(state)
        .esPrivada(false)
        .maxJugadores(2)
        .numRondas(10)
        .build();

    game.setId(GAME_ID);
    return game;
  }

  private GameState createGameState(Round round) {
    return GameState.builder()
        .gameId(GAME_ID)
        .roundNumber(round.getRoundNumber())
        .players(List.of(
            new PlayerOnGame(1, "player1", 0),
            new PlayerOnGame(2, "player2", 0)
        ))
        .currentRound(round)
        .cardTypes(createCardTypes())
        .build();
  }

  private GameState createGameStateWith4Players(Round round, Set<Integer> inactivePlayerIds) {
    return GameState.builder()
        .gameId(GAME_ID)
        .roundNumber(round.getRoundNumber())
        .players(List.of(
            new PlayerOnGame(10, "player0", 0),
            new PlayerOnGame(11, "player1", 0),
            new PlayerOnGame(12, "player2", 0),
            new PlayerOnGame(13, "player3", 0)
        ))
        .currentRound(round)
        .cardTypes(createCardTypes())
        .inactivePlayerIds(inactivePlayerIds)
        .build();
  }

  private Round createRound(Integer roundNumber, RoundPhase phase) {
    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(phase)
        .leader(0)
        .turn(0)
        .bets(new HashMap<>())
        .wonTricks(new HashMap<>())
        .results(new ArrayList<>())
        .completedTricks(new ArrayList<>())
        .hands(new ArrayList<>())
        .summaryAcknowledgements(new java.util.HashSet<>())
        .build();
  }

  private List<CardType> createCardTypes() {
    return List.of(
        CardType.builder().id("black-1").build(),
        CardType.builder().id("black-2").build(),
        CardType.builder().id("black-3").build(),
        CardType.builder().id("black-4").build(),
        CardType.builder().id("black-5").build(),
        CardType.builder().id("black-6").build()
    );
  }
}
