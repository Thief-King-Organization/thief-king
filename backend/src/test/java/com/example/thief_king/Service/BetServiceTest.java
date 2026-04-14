package com.example.thief_king.service;

import com.example.thief_king.model.dto.game.BetDTO;
import com.example.thief_king.model.dto.game.BetUpdateEventDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.roundPhase;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.repository.PartidaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BetServiceTest {

  @Mock
  private GameService gameService;

  @Mock
  private PlayerService playerService;

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private GameEventPublisher gameEventPublisher;

  @Mock
  private PartidaRepository partidaRepository;

  @InjectMocks
  private BetService betService;

  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String HOST_EMAIL = "host@test.com";
  private static final Long GAME_ID = 100L;
  private static final int PLAYER_ID = 2;

  // ──────────────────────────────────────────────────
  // TESTS: makeBet - 404 Not Found cases
  // ──────────────────────────────────────────────────

  @Test
  void makeBetFailsIfGameNotFound() {
    // GIVEN
    Long nonExistentGameId = 999L;
    BetDTO dto = new BetDTO(1);

    when(gameService.findById(nonExistentGameId)).thenThrow(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida no encontrada"));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, nonExistentGameId, dto));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameStateManager, never()).getGame(anyLong());
    verify(gameEventPublisher, never()).betUpdate(any());
  }

  @Test
  void makeBetFailsIfUserNotFound() {
    // GIVEN
    Game game = createGameInProgress();
    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenThrow(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Ladrón no encontrado"));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameStateManager, never()).getGame(anyLong());
  }

  @Test
  void makeBetFailsIfPlayerNotInGame() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    // Need a valid round in betting phase to pass early validations
    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(roundPhase.APUESTAS)
        .turn(0)
        .bets(new HashMap<>())
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(new PlayerOnGame(1, "host", 0)));

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    when(gameService.findPlayerIndex(gameState, player.getId())).thenThrow(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida"));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameEventPublisher, never()).betUpdate(any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: makeBet - 409 Conflict cases
  // ──────────────────────────────────────────────────

  @Test
  void makeBetFailsIfNotInBettingPhase() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(roundPhase.JUEGO) // Not APUESTAS
        .turn(0)
        .bets(new HashMap<>())
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(new PlayerOnGame(1, "host", 0), new PlayerOnGame(PLAYER_ID, "player", 1)));

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    // No need to mock findPlayerIndex because validation fails before reaching it

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("fase de apuestas"));
  }

  @Test
  void makeBetFailsIfNotPlayerTurn() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(roundPhase.APUESTAS)
        .turn(0) // Player 0's turn
        .bets(new HashMap<>())
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(new PlayerOnGame(1, "host", 0), new PlayerOnGame(PLAYER_ID, "player", 1)));

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    when(gameService.findPlayerIndex(gameState, player.getId())).thenReturn(1); // Player index is 1

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("turno"));
  }

  @Test
  void makeBetFailsIfDuplicateBet() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    HashMap<Integer, Integer> existingBets = new HashMap<>();
    existingBets.put(1, 2); // Player 1 already bet

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(roundPhase.APUESTAS)
        .turn(1) // Player 1's turn
        .bets(existingBets)
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(new PlayerOnGame(1, "host", 0), new PlayerOnGame(PLAYER_ID, "player", 1)));

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    when(gameService.findPlayerIndex(gameState, player.getId())).thenReturn(1);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Ya has realizado tu apuesta en esta ronda", ex.getReason());
  }

  // ──────────────────────────────────────────────────
  // TESTS: makeBet - 400 Bad Request cases
  // ──────────────────────────────────────────────────

  @Test
  void makeBetFailsIfBetOutOfRange() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(roundPhase.APUESTAS)
        .turn(1)
        .bets(new HashMap<>())
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(new PlayerOnGame(1, "host", 0), new PlayerOnGame(PLAYER_ID, "player", 1)));

    BetDTO dto = new BetDTO(2); // Round number is 1, so max bet is 1

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    when(gameService.findPlayerIndex(gameState, player.getId())).thenReturn(1);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    assertTrue(ex.getReason().contains("entre 0 y 1"));
  }

  @Test
  void makeBetFailsIfLastPlayerBetsForbiddenAmount() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    // Simulating last player (index 2 of 3 players)
    // Previous bets: player 0 bet 1, player 1 bet 1 = total 2
    // Round number: 2
    // Forbidden bet: roundNumber - previousBetsTotal = 2 - 2 = 0
    // Last player betting 0 should fail
    HashMap<Integer, Integer> previousBets = new HashMap<>();
    previousBets.put(0, 1);
    previousBets.put(1, 1);

    Round currentRound = Round.builder()
        .roundNumber(2)
        .roundPhase(roundPhase.APUESTAS)
        .turn(2)
        .bets(previousBets)
        .leader(0)
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1),
            new PlayerOnGame(3, "third", 2)
        ));

    BetDTO dto = new BetDTO(0); // Forbidden bet for last player

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    when(gameService.findPlayerIndex(gameState, player.getId())).thenReturn(2);
    when(gameStateManager.isLastPlayerToBet(currentRound, 3)).thenReturn(true);
    when(gameStateManager.getPreviousBetsTotal(currentRound)).thenReturn(2);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("coincidiría con las bazas"));
  }

  // ──────────────────────────────────────────────────
  // TESTS: makeBet - Success cases
  // ──────────────────────────────────────────────────

  @Test
  void makeBetSuccessfullyChangesPhaseToPlayingWhenAllBet() {
    // GIVEN
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(roundPhase.APUESTAS)
        .turn(1)
        .bets(new HashMap<>())
        .leader(0)
        .build();

    GameState gameState = createGameStateWithRound(currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1),
            new PlayerOnGame(3, "third", 2)
        ));

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGame(GAME_ID)).thenReturn(gameState);
    when(gameService.findPlayerIndex(gameState, player.getId())).thenReturn(1);
    when(gameStateManager.areAllBetsDone(currentRound, 3)).thenReturn(true);

    // WHEN
    betService.makeBet(PLAYER_EMAIL, GAME_ID, dto);

    // THEN
    assertEquals(roundPhase.JUEGO, currentRound.getRoundPhase()); // Phase changed to PLAYING
    assertEquals(0, currentRound.getTurn()); // Turn set to leader

    verify(gameEventPublisher).betUpdate(any(BetUpdateEventDTO.class));
    verify(gameEventPublisher).roundPhase(GAME_ID, 1, "JUEGO");
  }

  // ──────────────────────────────────────────────────
  // Helper methods
  // ──────────────────────────────────────────────────

  private Game createGameInProgress() {
    Player host = createPlayer(HOST_EMAIL, 1);
    return Game.builder()
        .id(GAME_ID)
        .anfitrion(host)
        .maxJugadores(4)
        .esPrivada(false)
        .estado(GameStateEnum.EN_CURSO)
        .build();
  }

  private Player createPlayer(String email, int id) {
    Player player = new Player();
    player.setId(id);
    player.setEmail(email);
    player.setAlias("alias_" + id);
    return player;
  }

  private GameState createGameStateWithPlayers(List<PlayerOnGame> players) {
    return GameState.builder()
        .gameId(GAME_ID)
        .roundNumber(1)
        .players(players)
        .currentRound(null)
        .build();
  }

  private GameState createGameStateWithRound(Round round, List<PlayerOnGame> players) {
    return GameState.builder()
        .gameId(GAME_ID)
        .roundNumber(round.getRoundNumber())
        .players(players)
        .currentRound(round)
        .build();
  }
}