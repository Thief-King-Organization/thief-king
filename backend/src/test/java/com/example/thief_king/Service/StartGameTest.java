package com.example.thief_king.service;

import com.example.thief_king.mapper.GameMapper;
import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.repository.CardTypeRepository;
import com.example.thief_king.service.game.ScoreService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StartGameTest {

  @Mock
  private GameRepository gameRepository;

  @Mock
  private PlayerService playerService;

  @Mock
  private ParticipationService participationService;

  @Mock
  private GameEventPublisher gameEventPublisher;

  @Spy
  private GameMapper gameMapper;

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private CardTypeRepository cardTypeRepository;

  @Mock
  private GameRulesInterface gameRules;

  @Mock
  private ScoreService scoreService;

  @Mock
  private TableStateService tableStateService;

  @Mock
  private GameStateMapper gameStateMapper;

  @InjectMocks
  private GameService gameService;

  private static final String HOST_EMAIL = "host@test.com";
  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String EXTRA_PLAYER_EMAIL = "player3@test.com";
  private static final Long PARTIDA_ID = 100L;

  @Test
  void iniciarPartidaExitosamente() {
    // GIVEN
    Player anfitrion = crearJugador(HOST_EMAIL, 1);
    Player player2 = crearJugador(PLAYER_EMAIL, 2);
    Player player3 = crearJugador(EXTRA_PLAYER_EMAIL, 3);
    Game partida = crearPartida(anfitrion, 4, false, GameStateEnum.LOBBY);

    Participation p1 = crearParticipacion(anfitrion, partida, true);
    Participation p2 = crearParticipacion(player2, partida, false);
    Participation p3 = crearParticipacion(player3, partida, false);

    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participationService.findAllByPartidaId(PARTIDA_ID)).thenReturn(List.of(p1, p2, p3));
    when(cardTypeRepository.findAll()).thenReturn(List.of(new CardType()));
    when(gameStateManager.crearJuego(anyLong(), any(), any())).thenReturn(
        GameState.builder().gameId(PARTIDA_ID).build());

    // WHEN
    gameService.startGame(HOST_EMAIL, PARTIDA_ID);

    // THEN
    ArgumentCaptor<Game> captor = ArgumentCaptor.forClass(Game.class);
    verify(gameRepository).save(captor.capture());
    Game saved = captor.getValue();

    assertEquals(GameStateEnum.IN_PROGRESS, saved.getState());
    assertEquals(1, saved.getCurrentRound());
    assertEquals(0, saved.getCurrentTurn());

    verify(gameStateManager).crearJuego(eq(PARTIDA_ID), any(), any());
    verify(gameEventPublisher).gameRemoved(PARTIDA_ID);
    verify(gameEventPublisher).gameStarted(PARTIDA_ID);
  }

  @Test
  void iniciarPartidaPrivadaNoEmiteGameRemoved() {
    // GIVEN
    Player anfitrion = crearJugador(HOST_EMAIL, 1);
    Player player2 = crearJugador(PLAYER_EMAIL, 2);
    Player player3 = crearJugador(EXTRA_PLAYER_EMAIL, 3);
    Game partida = crearPartida(anfitrion, 4, true, GameStateEnum.LOBBY);

    Participation p1 = crearParticipacion(anfitrion, partida, true);
    Participation p2 = crearParticipacion(player2, partida, false);
    Participation p3 = crearParticipacion(player3, partida, false);

    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participationService.findAllByPartidaId(PARTIDA_ID)).thenReturn(List.of(p1, p2, p3));
    when(cardTypeRepository.findAll()).thenReturn(List.of(new CardType()));
    when(gameStateManager.crearJuego(anyLong(), any(), any())).thenReturn(
        GameState.builder().gameId(PARTIDA_ID).build());

    // WHEN
    gameService.startGame(HOST_EMAIL, PARTIDA_ID);

    // THEN
    verify(gameEventPublisher, never()).gameRemoved(any());
    verify(gameEventPublisher).gameStarted(PARTIDA_ID);
  }

  @Test
  void iniciarPartidaFallaPartidaNoEncontrada() {
    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  @Test
  void iniciarPartidaFallaNoEstaEnLobby() {
    Player anfitrion = crearJugador(HOST_EMAIL, 1);
    Game partida = crearPartida(anfitrion, 4, false, GameStateEnum.IN_PROGRESS);

    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  @Test
  void iniciarPartidaFallaNoEsAnfitrion() {
    Player anfitrion = crearJugador(HOST_EMAIL, 1);
    Player intruder = crearJugador("intruder@test.com", 99);
    Game partida = crearPartida(anfitrion, 4, false, GameStateEnum.LOBBY);

    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail("intruder@test.com")).thenReturn(Optional.of(intruder));

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame("intruder@test.com", PARTIDA_ID));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("Solo el anfitrión puede iniciar la partida", ex.getReason());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  @Test
  void iniciarPartidaFallaMenosDe2Jugadores() {
    Player anfitrion = crearJugador(HOST_EMAIL, 1);
    Player player2 = crearJugador(PLAYER_EMAIL, 2);
    Game partida = crearPartida(anfitrion, 4, false, GameStateEnum.LOBBY);
    Participation p1 = crearParticipacion(anfitrion, partida, true);
    Participation p2 = crearParticipacion(player2, partida, false);

    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participationService.findAllByPartidaId(PARTIDA_ID)).thenReturn(List.of(p1, p2));

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Se necesitan al menos 3 jugadores", ex.getReason());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  private Player crearJugador(String email, int id) {
    Player jugador = new Player();
    jugador.setId(id);
    jugador.setEmail(email);
    jugador.setAlias("alias_" + id);
    return jugador;
  }

  private Game crearPartida(Player anfitrion, Integer maxJugadores, boolean esPrivada, GameStateEnum lobby) {
    Game partida = Game.builder()
        .maxPlayers(maxJugadores)
        .isPrivate(esPrivada)
        .state(lobby)
        .host(anfitrion)
        .build();
    partida.setId(PARTIDA_ID);
    return partida;
  }

  private Participation crearParticipacion(Player jugador, Game partida, boolean esAnfitrion) {
    Participation p = Participation.builder()
        .player(jugador)
        .game(partida)
        .isHost(esAnfitrion)
        .build();
    p.setId(new ParticipationId(jugador.getId(), partida.getId()));
    return p;
  }
}
