package com.example.thief_king.service;

import com.example.thief_king.model.dto.game.BetDTO;
import com.example.thief_king.model.dto.game.BetUpdateEventDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.GameStateValidator;
import com.example.thief_king.service.game.bet.BetService;
import com.example.thief_king.service.game.bet.BetValidator;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashMap;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BetServiceTest {

  @Mock private GameService gameService;
  @Mock private PlayerService playerService;
  @Mock private GameStateManager gameStateManager;
  @Mock private GameEventPublisher gameEventPublisher;
  @Mock private GameStateValidator gameStateValidator;
  @Mock private ParticipacionService participacionService;
  @Mock private BetValidator betValidator;

  private BetService betService;

  @BeforeEach
  void setUp() {
    betService = new BetService(
        gameService,
        playerService,
        gameStateManager,
        gameEventPublisher,
        gameStateValidator,
        participacionService,
        betValidator
    );
    when(participacionService.existsPlayerInGame(anyString(), anyLong())).thenReturn(true);
  }

  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String HOST_EMAIL = "host@test.com";
  private static final Long GAME_ID = 100L;
  private static final int PLAYER_ID = 2;

  @Test
  void makeBetFailsIfGameNotFound() {
    BetDTO dto = new BetDTO(1);

    when(gameService.findById(999L)).thenThrow(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Partida no encontrada")
    );

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, 999L, dto)
    );

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameStateManager, never()).getGameState(anyLong());
    verify(gameEventPublisher, never()).betUpdate(any());
  }

  @Test
  void makeBetFailsIfUserNotFound() {
    Game game = createGameInProgress();
    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenThrow(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "Ladrón no encontrado")
    );

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameStateManager, never()).getGameState(anyLong());
  }

  @Test
  void makeBetFailsIfPlayerNotFoundInGameState() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    Round currentRound = createRound(RoundPhase.APUESTAS, 1, 0, new HashMap<>());
    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(new PlayerOnGame(1, "host", 0))
    );

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    when(playerService.findPlayerIndex(gameState, player.getId())).thenThrow(
        new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida")
    );

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameEventPublisher, never()).betUpdate(any());
  }

  @Test
  void makeBetFailsIfPlayerNotInGame() {
    BetDTO dto = new BetDTO(1);
    when(participacionService.existsPlayerInGame(anyString(), anyLong())).thenReturn(false);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("No perteneces a esta partida", ex.getReason());
    verify(gameService, never()).findById(anyLong());
    verify(gameStateManager, never()).getGameState(anyLong());
    verify(gameEventPublisher, never()).betUpdate(any());
  }

  @Test
  void makeBetFailsIfNotInBettingPhase() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    Round currentRound = createRound(RoundPhase.JUEGO, 1, 0, new HashMap<>());
    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1)
        )
    );

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "La ronda no está en fase de apuestas"))
        .when(gameStateValidator).validateRoundInBettingPhase(currentRound);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("fase de apuestas"));
  }

  @Test
  void makeBetFailsIfNotPlayerTurn() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    Round currentRound = createRound(RoundPhase.APUESTAS, 1, 0, new HashMap<>());
    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1)
        )
    );

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    when(playerService.findPlayerIndex(gameState, player.getId())).thenReturn(1);
    doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "No es tu turno"))
        .when(gameStateValidator).validatePlayerTurn(currentRound, 1);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("turno"));
  }

  @Test
  void makeBetFailsIfDuplicateBet() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    HashMap<Integer, Integer> existingBets = new HashMap<>();
    existingBets.put(1, 2);

    Round currentRound = createRound(RoundPhase.APUESTAS, 1, 1, existingBets);
    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1)
        )
    );

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    when(playerService.findPlayerIndex(gameState, player.getId())).thenReturn(1);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Ya has realizado tu apuesta en esta ronda", ex.getReason());
  }

  @Test
  void makeBetFailsIfBetOutOfRange() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    Round currentRound = createRound(RoundPhase.APUESTAS, 1, 1, new HashMap<>());
    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1)
        )
    );

    BetDTO dto = new BetDTO(2);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    when(playerService.findPlayerIndex(gameState, player.getId())).thenReturn(1);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    assertTrue(ex.getReason().contains("entre 0 y 1"));
  }

  @Test
  void makeBetFailsIfLastPlayerBetsForbiddenAmount() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    HashMap<Integer, Integer> previousBets = new HashMap<>();
    previousBets.put(0, 1);
    previousBets.put(1, 1);

    Round currentRound = createRound(RoundPhase.APUESTAS, 2, 2, previousBets);
    currentRound.setLeader(0);

    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1),
            new PlayerOnGame(3, "third", 2)
        )
    );

    BetDTO dto = new BetDTO(0);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    when(playerService.findPlayerIndex(gameState, player.getId())).thenReturn(2);
    when(betValidator.isLastPlayerToBet(currentRound, 3, Set.of())).thenReturn(true);
    when(betValidator.getPreviousBetsTotal(currentRound)).thenReturn(2);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> betService.makeBet(PLAYER_EMAIL, GAME_ID, dto)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("coincidiría con las bazas"));
  }

  @Test
  void makeBetSuccessfullyChangesPhaseToPlayingWhenAllBet() {
    Game game = createGameInProgress();
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);

    Round currentRound = createRound(RoundPhase.APUESTAS, 1, 1, new HashMap<>());
    currentRound.setLeader(0);

    GameState gameState = createGameStateWithRound(
        currentRound,
        List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1),
            new PlayerOnGame(3, "third", 2)
        )
    );

    BetDTO dto = new BetDTO(1);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);
    when(gameStateValidator.getCurrentRoundOrThrow(gameState)).thenReturn(currentRound);
    when(playerService.findPlayerIndex(gameState, player.getId())).thenReturn(1);
    when(betValidator.areAllBetsDone(currentRound, 3, Set.of())).thenReturn(true);

    betService.makeBet(PLAYER_EMAIL, GAME_ID, dto);

    assertEquals(RoundPhase.JUEGO, currentRound.getRoundPhase());
    assertEquals(0, currentRound.getTurn());

    assertNotNull(currentRound.getCurrentTrick());
    assertEquals(1, currentRound.getCurrentTrick().getTurn());
    assertEquals(currentRound.getLeader(), currentRound.getCurrentTrick().getLeader());
    assertFalse(currentRound.getCurrentTrick().getIsClosed());
    assertNotNull(currentRound.getCurrentTrick().getPlays());
    assertTrue(currentRound.getCurrentTrick().getPlays().isEmpty());

    verify(gameEventPublisher).betUpdate(any(BetUpdateEventDTO.class));
    verify(gameEventPublisher).roundPhase(GAME_ID, 1, "JUEGO");
  }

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

  private Round createRound(
      RoundPhase phase,
      int roundNumber,
      int turn,
      HashMap<Integer, Integer> bets
  ) {
    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(phase)
        .turn(turn)
        .leader(0)
        .bets(bets)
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