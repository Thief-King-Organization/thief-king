package com.example.thief_king.service.game.leave;

import com.example.thief_king.model.dto.game.PlayerLeftGameEventDTO;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Deck;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LeaveGameServiceTest {

  @Mock private GameRepository gameRepository;
  @Mock private PlayerService playerService;
  @Mock private GameStateManager gameStateManager;
  @Mock private GameEventPublisher gameEventPublisher;
  @Mock private ParticipacionService participacionService;

  @InjectMocks
  private LeaveGameService leaveGameService;

  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String HOST_EMAIL = "host@test.com";
  private static final Long GAME_ID = 100L;
  private static final int PLAYER_ID = 2;

  // ──────────────────────────────────────────────────
  // TESTS: Validation
  // ──────────────────────────────────────────────────

  @Test
  void leaveGameFailsIfGameNotFound() {
    // GIVEN
    when(gameRepository.findById(999L)).thenReturn(Optional.empty());
    String email = PLAYER_EMAIL;

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> leaveGameService.leaveGame(email, 999L));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());

    verify(playerService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).getGameState(anyLong());
    verify(gameEventPublisher, never()).playerLeftGame(any());
  }

  @Test
  void leaveGameFailsIfGameNotInProgress() {
    // GIVEN
    Game game = createGame(GameStateEnum.LOBBY);
    String email = PLAYER_EMAIL;

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> leaveGameService.leaveGame(email, GAME_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en curso", ex.getReason());

    verify(playerService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).getGameState(anyLong());
    verify(gameEventPublisher, never()).playerLeftGame(any());
  }

  @Test
  void leaveGameFailsIfPlayerNotFound() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    String email = PLAYER_EMAIL;

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> leaveGameService.leaveGame(email, GAME_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(gameStateManager, never()).getGameState(anyLong());
    verify(gameEventPublisher, never()).playerLeftGame(any());
  }

  @Test
  void leaveGameFailsIfPlayerNotInGame() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    String email = player.getEmail();

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.of(player));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(false);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> leaveGameService.leaveGame(email, GAME_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("No estás en esta partida", ex.getReason());

    verify(gameStateManager, never()).getGameState(anyLong());
    verify(gameEventPublisher, never()).playerLeftGame(any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: Phase rejection
  // ──────────────────────────────────────────────────

  @Test
  void leaveGameRejectsDuringPuntuacionPhase() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    String email = player.getEmail();

    Round currentRound = createRound(RoundPhase.PUNTUACION, 1, 0);
    GameState gameState = createGameState(currentRound, List.of(
        new PlayerOnGame(player.getId(), player.getAlias(), 0)
    ));

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.of(player));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> leaveGameService.leaveGame(email, GAME_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("puntuación"));

    verify(gameEventPublisher, never()).playerLeftGame(any());
    verify(gameEventPublisher, never()).publishTableStateChanged(anyLong());
  }

  @Test
  void leaveGameRejectsDuringCerradaPhase() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    String email = player.getEmail();

    Round currentRound = createRound(RoundPhase.CERRADA, 1, 0);
    GameState gameState = createGameState(currentRound, List.of(
        new PlayerOnGame(player.getId(), player.getAlias(), 0)
    ));

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.of(player));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> leaveGameService.leaveGame(email, GAME_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertTrue(ex.getReason().contains("puntuación"));

    verify(gameEventPublisher, never()).playerLeftGame(any());
    verify(gameEventPublisher, never()).publishTableStateChanged(anyLong());
  }

  // ──────────────────────────────────────────────────
  // TESTS: Betting phase leave
  // ──────────────────────────────────────────────────

  @Test
  void leaveGameDuringBettingPhaseResetsBets() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    game.setScoringMethod(ScoringMethod.CLASSIC);
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    Player host = createPlayer(HOST_EMAIL, 1);
    Player thirdPlayer = createPlayer("third@test.com", 3);
    Player fourthPlayer = createPlayer("fourth@test.com", 4);
    String email = player.getEmail();

    HashMap<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 2);
    bets.put(1, 1);

    Round currentRound = createRound(RoundPhase.APUESTAS, 2, 0, bets);
    currentRound.setLeader(0);

    List<Card> playerCards = List.of(createCard(101), createCard(102));
    Hand playerHand = Hand.builder()
        .playerIndex(1)
        .cards(new ArrayList<>(playerCards))
        .build();

    Hand hostHand = Hand.builder()
        .playerIndex(0)
        .cards(List.of(createCard(201)))
        .build();

    currentRound.setHands(List.of(playerHand, hostHand));

    Deck deck = new Deck();
    deck.setCards(new ArrayList<>(List.of(createCard(301))));
    int initialDeckSize = deck.getCards().size();

    List<PlayerOnGame> players = List.of(
        new PlayerOnGame(host.getId(), host.getAlias(), 0),
        new PlayerOnGame(player.getId(), player.getAlias(), 0),
        new PlayerOnGame(thirdPlayer.getId(), thirdPlayer.getAlias(), 0),
        new PlayerOnGame(fourthPlayer.getId(), fourthPlayer.getAlias(), 0)
    );

    GameState gameState = createGameState(currentRound, players);
    gameState.setDeck(deck);
    gameState.setInactivePlayerIds(new HashSet<>());

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.of(player));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    // WHEN
    leaveGameService.leaveGame(email, GAME_ID);

    // THEN
    // Bets cleared
    assertTrue(currentRound.getBets().isEmpty());

    // Leader and turn reset to first active (player 0)
    assertEquals(0, currentRound.getLeader());
    assertEquals(0, currentRound.getTurn());

    // Player marked as inactive
    assertTrue(gameState.getInactivePlayerIds().contains(1));

    // Cards returned to deck
    assertEquals(initialDeckSize + 2, deck.getCards().size());

    // Events emitted
    verify(gameEventPublisher).playerLeftGame(any(PlayerLeftGameEventDTO.class));
    verify(gameEventPublisher).publishTableStateChanged(GAME_ID);

    // Game does NOT finish — active count stays >= 3 (4 players, 1 leaves → 3 active)
    verify(gameStateManager, never()).finishGame(any(), any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: Play phase leave
  // ──────────────────────────────────────────────────

  @Test
  void leaveGameDuringPlayPhaseAdvancesTurn() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    game.setScoringMethod(ScoringMethod.CLASSIC);
    Player player = createPlayer(PLAYER_EMAIL, PLAYER_ID);
    Player host = createPlayer(HOST_EMAIL, 1);
    Player thirdPlayer = createPlayer("third@test.com", 3);
    Player fourthPlayer = createPlayer("fourth@test.com", 4);
    String email = player.getEmail();

    // Player 1 is current turn
    Round currentRound = createRound(RoundPhase.JUEGO, 2, 1);
    currentRound.setLeader(0);

    List<Card> playerCards = List.of(createCard(101));
    Hand playerHand = Hand.builder()
        .playerIndex(1)
        .cards(new ArrayList<>(playerCards))
        .build();

    currentRound.setHands(List.of(playerHand));

    Deck deck = new Deck();
    deck.setCards(new ArrayList<>(List.of(createCard(301))));
    int initialDeckSize = deck.getCards().size();

    // 4 players so after leaving (player index 1), active count is 3 (not < 3)
    List<PlayerOnGame> players = List.of(
        new PlayerOnGame(host.getId(), host.getAlias(), 0),
        new PlayerOnGame(player.getId(), player.getAlias(), 0),
        new PlayerOnGame(thirdPlayer.getId(), thirdPlayer.getAlias(), 0),
        new PlayerOnGame(fourthPlayer.getId(), fourthPlayer.getAlias(), 0)
    );

    GameState gameState = createGameState(currentRound, players);
    gameState.setDeck(deck);
    gameState.setInactivePlayerIds(new HashSet<>());

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.of(player));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    // WHEN
    leaveGameService.leaveGame(email, GAME_ID);

    // THEN
    // Turn advanced to the next active player after index 1
    // With 4 players, next active after 1 is 2 (indices 0,2,3 active after leave)
    assertEquals(2, currentRound.getTurn());

    // Leader unchanged
    assertEquals(0, currentRound.getLeader());

    // Player marked as inactive
    assertTrue(gameState.getInactivePlayerIds().contains(1));

    // Cards returned to deck
    assertEquals(initialDeckSize + 1, deck.getCards().size());

    // Events emitted
    verify(gameEventPublisher).playerLeftGame(any(PlayerLeftGameEventDTO.class));
    verify(gameEventPublisher).publishTableStateChanged(GAME_ID);

    // Game does NOT finish — active count stays >= 3
    verify(gameStateManager, never()).finishGame(any(), any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: Minimum players finish
  // ──────────────────────────────────────────────────

  @Test
  void leaveGameWithActivePlayersLessThan3FinishesGame() {
    // GIVEN
    Game game = createGame(GameStateEnum.EN_CURSO);
    game.setScoringMethod(ScoringMethod.CLASSIC);
    Player host = createPlayer(HOST_EMAIL, 1);
    Player player2 = createPlayer("player2@test.com", 2);
    Player player3 = createPlayer(PLAYER_EMAIL, 3);
    String email = player3.getEmail();

    Round currentRound = createRound(RoundPhase.APUESTAS, 1, 0);
    currentRound.setLeader(0);

    Deck deck = new Deck();
    deck.setCards(new ArrayList<>(List.of(createCard(301))));

    // 3 players total, leaving makes it 2 active -> < 3
    List<PlayerOnGame> players = List.of(
        new PlayerOnGame(host.getId(), host.getAlias(), 0),
        new PlayerOnGame(player2.getId(), player2.getAlias(), 0),
        new PlayerOnGame(player3.getId(), player3.getAlias(), 0)
    );

    GameState gameState = createGameState(currentRound, players);
    gameState.setDeck(deck);
    gameState.setInactivePlayerIds(new HashSet<>());

    when(gameRepository.findById(GAME_ID)).thenReturn(Optional.of(game));
    when(playerService.getJugadorByEmail(email)).thenReturn(Optional.of(player3));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(gameState);

    // WHEN
    leaveGameService.leaveGame(email, GAME_ID);

    // THEN
    // Game auto-finishes — active players dropped to 2 (< 3)
    verify(gameStateManager).finishGame(game, gameState);
    verify(gameEventPublisher).roundPhase(GAME_ID, currentRound.getRoundNumber(), "GAME_FINISHED");

    // Player marked inactive
    assertTrue(gameState.getInactivePlayerIds().contains(2));

    // Normal events emitted (same as any other leave)
    verify(gameEventPublisher).playerLeftGame(any(PlayerLeftGameEventDTO.class));
    verify(gameEventPublisher).publishTableStateChanged(GAME_ID);
  }

  // ──────────────────────────────────────────────────
  // Helper methods
  // ──────────────────────────────────────────────────

  private Game createGame(GameStateEnum estado) {
    Player host = createPlayer(HOST_EMAIL, 1);
    return Game.builder()
        .id(GAME_ID)
        .anfitrion(host)
        .maxJugadores(4)
        .esPrivada(false)
        .estado(estado)
        .scoringMethod(ScoringMethod.CLASSIC)
        .build();
  }

  private Player createPlayer(String email, int id) {
    Player player = new Player();
    player.setId(id);
    player.setEmail(email);
    player.setAlias("alias_" + id);
    return player;
  }

  private Round createRound(RoundPhase phase, int roundNumber, int turn) {
    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(phase)
        .turn(turn)
        .leader(0)
        .bets(new HashMap<>())
        .hands(new ArrayList<>())
        .build();
  }

  private Round createRound(RoundPhase phase, int roundNumber, int turn, HashMap<Integer, Integer> bets) {
    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(phase)
        .turn(turn)
        .leader(0)
        .bets(bets)
        .hands(new ArrayList<>())
        .build();
  }

  private GameState createGameState(Round round, List<PlayerOnGame> players) {
    return GameState.builder()
        .gameId(GAME_ID)
        .roundNumber(round.getRoundNumber())
        .players(players)
        .currentRound(round)
        .build();
  }

  private Card createCard(Integer id) {
    return Card.builder()
        .id(id)
        .build();
  }
}
