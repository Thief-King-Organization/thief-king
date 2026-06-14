package com.example.thief_king.service;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.repository.TipoCartaRepository;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

import org.junit.jupiter.api.BeforeEach;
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
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PartidaServiceTest {

  @Mock
  private GameRepository partidaRepository;

  @Mock
  private PlayerService jugadorService;

  @Mock
  private ParticipacionService participacionService;

  @Mock
  private GameEventPublisher publicGamesEvents;

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private TipoCartaRepository tipoCartaRepository;

  @Mock
  private GameRulesInterface gameRules;

  @Spy
  private PartidaMapper partidaMapper;

  @InjectMocks
  private GameService partidaService;

  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String HOST_EMAIL = "host@test.com";
  private static final Long PARTIDA_ID = 100L;
  private static final String VALID_CODE_10 = "ABCDEFGHIJ";

  @BeforeEach
  void setUp() {
    lenient().when(participacionService.existsPlayerInGame(anyString(), anyLong())).thenReturn(true);
  }

  @Test
  void createPartidaPublicaCorrectly() {
    // GIVEN
    CrearPartidaDTO dto = new CrearPartidaDTO(4, 5, false, ScoringMethod.CLASSIC);
    Player anfitrion = createHost();
    String email = anfitrion.getEmail();
    Long expectedPartidaId = PARTIDA_ID;

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertNotNull(partidaId);
    assertEquals(expectedPartidaId, partidaId);

    ArgumentCaptor<Game> partidaCaptor = ArgumentCaptor.forClass(Game.class);
    verify(partidaRepository).save(partidaCaptor.capture());
    Game savedPartida = partidaCaptor.getValue();

    assertEquals(4, savedPartida.getMaxJugadores());
    assertFalse(savedPartida.getEsPrivada());
    assertNull(savedPartida.getCodigo());
    assertEquals(GameStateEnum.LOBBY, savedPartida.getEstado());

    ArgumentCaptor<Participation> participacionCaptor = ArgumentCaptor.forClass(Participation.class);
    verify(participacionService).save(participacionCaptor.capture());
    Participation savedParticipacion = participacionCaptor.getValue();

    assertEquals(anfitrion, savedParticipacion.getPlayer());
    assertEquals(expectedPartidaId, savedParticipacion.getGame().getId());
    assertTrue(savedParticipacion.getIsHost());

    assertEquals(5, savedPartida.getNumRondas());
  }

  @Test
  void createPartidaPrivadaGeneratesCode() {
    // GIVEN

    CrearPartidaDTO dto = new CrearPartidaDTO(2, 5, true, ScoringMethod.CLASSIC);
    Player anfitrion = createHost();
    String email = anfitrion.getEmail();
    Long partidaId = PARTIDA_ID;

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));
    when(partidaRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(partidaId);
      return p;
    });

    // WHEN
    partidaService.crearPartida(email, dto);

    // THEN
    ArgumentCaptor<Game> captor = ArgumentCaptor.forClass(Game.class);
    verify(partidaRepository).save(captor.capture());
    Game savedPartida = captor.getValue();

    assertTrue(savedPartida.getEsPrivada());
    assertNotNull(savedPartida.getCodigo());
    assertEquals(10, savedPartida.getCodigo().length());
  }

  @Test
  void createPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(4, 5, false, ScoringMethod.CLASSIC);

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(true);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.crearPartida(email, dto));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Ya estás en una partida activa", ex.getReason());

    verify(partidaRepository, never()).save(any());
  }

  @Test
  void createPartidaFailsIfUserNotFound() {
    // GIVEN
    String email = "ghost@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(4, 5, false, ScoringMethod.CLASSIC);

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.crearPartida(email, dto));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
  }

  @Test
  void createPartidaPublicaEmiteEventoCreated() {
    // GIVEN
    Long expectedPartidaId = PARTIDA_ID;
    CrearPartidaDTO dto = new CrearPartidaDTO(4, 5, false, ScoringMethod.CLASSIC);
    Player anfitrion = createHost();
    String email = anfitrion.getEmail();

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participation.class));

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertEquals(expectedPartidaId, partidaId);

    ArgumentCaptor<PublicGameDTO> payloadCaptor = ArgumentCaptor.forClass(PublicGameDTO.class);
    verify(publicGamesEvents, times(1)).created(payloadCaptor.capture());

    PublicGameDTO payload = payloadCaptor.getValue();
    assertEquals(expectedPartidaId, payload.id());
    assertEquals(4, payload.maxJugadores());
    assertEquals(1, payload.jugadoresActuales());
    assertEquals(5, payload.numRondas());
  }

  @Test
  void createPartidaPrivadaNoEmiteEventoCreated() {
    // GIVEN
    Long expectedPartidaId = PARTIDA_ID;
    CrearPartidaDTO dto = new CrearPartidaDTO(2, 5, true, ScoringMethod.CLASSIC);

    Player anfitrion = createHost();
    String email = anfitrion.getEmail();

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participation.class));

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertEquals(expectedPartidaId, partidaId);
    verify(publicGamesEvents, never()).created(any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: unirseAPartida
  // ──────────────────────────────────────────────────

  @Test
  void joinPartidaPublicaCorrectly() {
    JoinSetup s = prepareJoinSetup(false);
    when(partidaRepository.findById(s.partida().getId())).thenReturn(Optional.of(s.partida()));

    partidaService.unirseAPartidaPublica(s.email(), s.partida().getId());

    ArgumentCaptor<Participation> captor = ArgumentCaptor.forClass(Participation.class);
    verify(participacionService).save(captor.capture());
    Participation saved = captor.getValue();

    assertEquals(s.jugador(), saved.getPlayer());
    assertEquals(s.partida(), saved.getGame());
    assertFalse(saved.getIsHost());

    verify(publicGamesEvents).playerJoined(any(PublicGameDTO.class));
  }

  @Test
  void joinPartidaPrivadaCorrectly() {
    String validCode = VALID_CODE_10;
    JoinSetup s = prepareJoinSetup(true);
    when(partidaRepository.findByCodigo(validCode)).thenReturn(Optional.of(s.partida()));

    partidaService.unirseAPartidaPrivada(s.email(), validCode);

    ArgumentCaptor<Participation> captor = ArgumentCaptor.forClass(Participation.class);
    verify(participacionService).save(captor.capture());
  }

  @Test
  void joinPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";

    Player jugador = createPlayer(email, 2);
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long partidaId = partida.getId();
    partida.setParticipations(java.util.List.of());

    when(partidaRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(true);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.unirseAPartidaPublica(email, partidaId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Ya estás en una partida activa", ex.getReason());
    verify(participacionService, never()).save(any());
  }

  @Test
  void joinPartidaFailsIfGameFull() {
    // GIVEN
    String email = PLAYER_EMAIL;

    Player jugador = createPlayer(email, 2);

    Player anfitrion = createHost();

    Game partida = createGame(anfitrion, 2, false, GameStateEnum.LOBBY);
    Long partidaId = partida.getId();

    Participation p1 = Participation.builder().id(new ParticipationId(1, partidaId)).build();
    Participation p2 = Participation.builder().id(new ParticipationId(3, partidaId)).build();
    partida.setParticipations(java.util.List.of(p1, p2));

    when(partidaRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.unirseAPartidaPublica(email, partidaId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida está llena", ex.getReason());
    verify(participacionService, never()).save(any());
  }

  @Test
  void joinPartidaFailsIfGameNotInLobby() {
    // GIVEN
    String email = PLAYER_EMAIL;

    Player jugador = createPlayer(email, 2);
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.EN_CURSO);
    Long partidaId = partida.getId();
    partida.setParticipations(java.util.List.of());

    when(partidaRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.unirseAPartidaPublica(email, partidaId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());
    verify(participacionService, never()).save(any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: abandonarPartida
  // ──────────────────────────────────────────────────

  @Test
  void abandonarPartidaFailsIfGameNotFound() {
    // GIVEN
    String email = PLAYER_EMAIL;
    Long gameId = 999L;

    when(partidaRepository.findById(gameId)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.leaveLobby(email, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());
    verify(participacionService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaFailsIfPlayerNotFound() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);

    when(partidaRepository.findById(partida.getId())).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.empty());

    Long gameId = partida.getId();

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.leaveLobby(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());
    verify(participacionService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaFailsIfPlayerNotInGame() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Player jugador = createPlayer(PLAYER_EMAIL, 2);

    when(partidaRepository.findById(partida.getId())).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(false);

    Long gameId = partida.getId();

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.leaveLobby(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("No estás en esta partida", ex.getReason());
    verify(participacionService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaLastPlayerDeletesPublicGame() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(0L);

    // WHEN
    partidaService.leaveLobby(HOST_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipationId.class));
    verify(participacionService).flush();
    verify(partidaRepository).delete(partida);
    verify(publicGamesEvents).gameRemoved(gameId);
    verify(publicGamesEvents, never()).playerLeft(any());
    verify(publicGamesEvents, never()).lobbyUpdated(anyLong(), any());
  }

  @Test
  void abandonarPartidaLastPlayerDeletesPrivateGameNoEvent() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, true, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(0L);

    // WHEN
    partidaService.leaveLobby(HOST_EMAIL, gameId);

    // THEN
    verify(partidaRepository).delete(partida);
    verify(publicGamesEvents, never()).gameRemoved(anyLong());
    verify(publicGamesEvents, never()).playerLeft(any());
  }

  @Test
  void abandonarPartidaNonHostPublicEmitsPlayerLeft() {
    // GIVEN
    Player anfitrion = createHost();
    Player jugador = createPlayer(PLAYER_EMAIL, 2);
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(1L);
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of());

    // WHEN
    partidaService.leaveLobby(PLAYER_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipationId.class));
    verify(partidaRepository, never()).delete(any());

    verify(publicGamesEvents).playerLeft(any(PublicGameDTO.class));
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  @Test
  void abandonarPartidaNonHostPrivateNoPlayerLeftEvent() {
    // GIVEN
    Player anfitrion = createHost();
    Player jugador = createPlayer(PLAYER_EMAIL, 2);
    Game partida = createGame(anfitrion, 4, true, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(1L);
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of());

    // WHEN
    partidaService.leaveLobby(PLAYER_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipationId.class));
    verify(partidaRepository, never()).delete(any());

    verify(publicGamesEvents, never()).playerLeft(any());
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  @Test
  void abandonarPartidaHostLeavesReassignsHost() {
    // GIVEN
    Player anfitrion = createHost();
    Player jugador2 = createPlayer(PLAYER_EMAIL, 2);
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    Participation newHostParticipacion = createParticipation(jugador2, partida, false);

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(1L);
    when(participacionService.findFirstByPartidaId(gameId)).thenReturn(newHostParticipacion);
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of(newHostParticipacion));

    // WHEN
    partidaService.leaveLobby(HOST_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipationId.class));

    assertTrue(newHostParticipacion.getIsHost());
    verify(participacionService).save(newHostParticipacion);

    assertEquals(jugador2, partida.getAnfitrion());
    verify(partidaRepository).save(partida);

    verify(publicGamesEvents).playerLeft(any(PublicGameDTO.class));
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  // ──────────────────────────────────────────────────
  // TESTS: findAllPublicGames
  // ──────────────────────────────────────────────────

  @Test
  void findAllPublicGamesReturnsListCorrectly() {
    // GIVEN
    Player anfitrion1 = createHost();
    anfitrion1.setAlias("host1");
    Player anfitrion2 = createPlayer("other@test.com", 3);
    anfitrion2.setAlias("host2");

    Game partida1 = createGame(anfitrion1, 4, false, GameStateEnum.LOBBY);
    partida1.setId(1L);
    partida1.setParticipations(java.util.List.of(
        createParticipation(anfitrion1, partida1, true)));

    Game partida2 = createGame(anfitrion2, 6, false, GameStateEnum.LOBBY);
    partida2.setId(2L);
    partida2.setParticipations(java.util.List.of(
        createParticipation(anfitrion2, partida2, true)));

    when(partidaRepository.findAllPublicGamesInLobbyState()).thenReturn(java.util.List.of(partida1, partida2));

    // WHEN
    java.util.List<PublicGameDTO> result = partidaService.findAllPublicGamesInLobbyState();

    // THEN
    assertEquals(2, result.size());
    verify(partidaRepository).findAllPublicGamesInLobbyState();
  }

  @Test
  void findAllPublicGamesReturnsEmptyList() {
    // GIVEN
    when(partidaRepository.findAllPublicGamesInLobbyState()).thenReturn(java.util.List.of());

    // WHEN
    java.util.List<PublicGameDTO> result = partidaService.findAllPublicGamesInLobbyState();

    // THEN
    assertTrue(result.isEmpty());
    verify(partidaRepository).findAllPublicGamesInLobbyState();
  }

  @Test
  void findAllPublicGamesMapsFieldsCorrectly() {
    // GIVEN
    Player anfitrion = createHost();
    anfitrion.setAlias("kingThief");

    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    partida.setId(42L);

    Participation p1 = createParticipation(anfitrion, partida, true);
    Player jugador2 = createPlayer(PLAYER_EMAIL, 2);
    Participation p2 = createParticipation(jugador2, partida, false);
    partida.setParticipations(java.util.List.of(p1, p2));

    when(partidaRepository.findAllPublicGamesInLobbyState()).thenReturn(java.util.List.of(partida));

    // WHEN
    java.util.List<PublicGameDTO> result = partidaService.findAllPublicGamesInLobbyState();

    // THEN
    assertEquals(1, result.size());
    PublicGameDTO dto = result.get(0);
    assertEquals(42L, dto.id());
    assertEquals(4, dto.maxJugadores());
    assertEquals(2, dto.jugadoresActuales());
    assertEquals("kingThief", dto.anfitrion());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getLobbyData
  // ──────────────────────────────────────────────────

  @Test
  void getLobbyDataReturnsCorrectly() {
    // GIVEN
    Player anfitrion = createHost();
    anfitrion.setAlias("lobbyHost");
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    Participation participacion = createParticipation(anfitrion, partida, true);

    when(participacionService.existsPlayerInGame(anfitrion.getEmail(), gameId)).thenReturn(true);
    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of(participacion));

    // WHEN
    LobbyDTO result = partidaService.getLobbyData(anfitrion.getEmail(), gameId);

    // THEN
    assertNotNull(result);
    assertEquals(gameId, result.id());
    assertEquals(4, result.maxJugadores());
    assertFalse(result.esPrivada());
    assertEquals("lobbyHost", result.anfitrion());
    assertEquals(1, result.jugadores().size());
    assertTrue(result.jugadores().get(0).esAnfitrion());
  }

  @Test
  void getLobbyDataFailsIfGameNotFound() {
    // GIVEN
    Long gameId = 999L;
    when(participacionService.existsPlayerInGame(PLAYER_EMAIL, gameId)).thenReturn(true);
    when(partidaRepository.findById(gameId)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getLobbyData(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());
  }

  @Test
  void getLobbyDataFailsIfPlayerNotInGame() {
    // GIVEN
    when(participacionService.existsPlayerInGame(anyString(), anyLong())).thenReturn(false);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getLobbyData(PLAYER_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("No perteneces a esta partida", ex.getReason());

    verify(partidaRepository, never()).findById(anyLong());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getActiveGameId
  // ──────────────────────────────────────────────────

  @Test
  void getActiveGameIdReturnsIdWhenActive() {
    // GIVEN
    String email = PLAYER_EMAIL;
    Long expectedId = 42L;

    when(partidaRepository.findActiveGameIdByEmail(email)).thenReturn(Optional.of(expectedId));

    // WHEN
    Long result = partidaService.getActiveGameId(email);

    // THEN
    assertEquals(expectedId, result);
    verify(partidaRepository).findActiveGameIdByEmail(email);
  }

  @Test
  void getActiveGameIdReturnsNullWhenNoActiveGame() {
    // GIVEN
    String email = PLAYER_EMAIL;

    when(partidaRepository.findActiveGameIdByEmail(email)).thenReturn(Optional.empty());

    // WHEN
    Long result = partidaService.getActiveGameId(email);

    // THEN
    assertNull(result);
    verify(partidaRepository).findActiveGameIdByEmail(email);
  }

    // ──────────────────────────────────────────────────
  // TESTS: startGame / iniciarPartida
  // ──────────────────────────────────────────────────

  @Test
  void startGameFailsIfGameNotFound() {
    // GIVEN
    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.startGame(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());

    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).createGame(anyLong(), any(), any());
    verify(publicGamesEvents, never()).gameStarted(anyLong());
  }

  @Test
  void startGameFailsIfGameIsNotInLobbyState() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.startGame(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).createGame(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfUserNotFound() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.startGame(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).createGame(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfRequesterIsNotHost() {
    // GIVEN
    Player host = createHost();
    Player player = createPlayer(PLAYER_EMAIL, 2);
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(player));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.startGame(PLAYER_EMAIL, game.getId()));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("Solo el anfitrión puede iniciar la partida", ex.getReason());

    verify(participacionService, never()).findAllByPartidaId(anyLong());
    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).createGame(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfThereAreLessThanThreePlayers() {
    // GIVEN
    Player host = createHost();
    Player player = createPlayer(PLAYER_EMAIL, 2);
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    Participation p1 = createParticipation(host, game, true);
    Participation p2 = createParticipation(player, game, false);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participacionService.findAllByPartidaId(game.getId())).thenReturn(List.of(p1, p2));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.startGame(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Se necesitan al menos 3 jugadores", ex.getReason());

    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).createGame(anyLong(), any(), any());
    verify(publicGamesEvents, never()).gameStarted(anyLong());
  }

  @Test
  void startPublicGameSuccessfully() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Player player3 = createPlayer("player3@test.com", 3);
    player3.setAlias("player3");

    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);
    Long gameId = game.getId();

    Participation p1 = createParticipation(host, game, true);
    Participation p2 = createParticipation(player2, game, false);
    Participation p3 = createParticipation(player3, game, false);

    List<Participation> participations = List.of(p1, p2, p3);
    List<CardType> cardTypes = List.of(mock(CardType.class), mock(CardType.class));

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(participations);
    when(tipoCartaRepository.findAll()).thenReturn(cardTypes);
    when(partidaRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // WHEN
    partidaService.startGame(HOST_EMAIL, gameId);

    // THEN
    assertEquals(GameStateEnum.EN_CURSO, game.getEstado());
    assertEquals(1, game.getRondaActual());
    assertEquals(0, game.getTurnoActual());

    verify(partidaRepository).save(game);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<PlayerOnGame>> playersCaptor = ArgumentCaptor.forClass(List.class);
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<CardType>> cardTypesCaptor = ArgumentCaptor.forClass(List.class);

    verify(gameStateManager).createGame(eq(gameId), playersCaptor.capture(), cardTypesCaptor.capture());

    List<PlayerOnGame> playersInGame = playersCaptor.getValue();
    assertEquals(3, playersInGame.size());

    assertEquals(host.getId(), playersInGame.get(0).jugadorId());
    assertEquals("host", playersInGame.get(0).alias());

    assertEquals(player2.getId(), playersInGame.get(1).jugadorId());
    assertEquals("player2", playersInGame.get(1).alias());

    assertEquals(player3.getId(), playersInGame.get(2).jugadorId());
    assertEquals("player3", playersInGame.get(2).alias());

    assertEquals(cardTypes, cardTypesCaptor.getValue());

    verify(publicGamesEvents).gameRemoved(gameId);
    verify(publicGamesEvents).gameStarted(gameId);
    verify(publicGamesEvents).roundPhase(gameId, 1, "SHUFFLING");
  }

  @Test
  void startPrivateGameSuccessfullyDoesNotEmitGameRemoved() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Player player3 = createPlayer("player3@test.com", 3);
    player3.setAlias("player3");

    Game game = createGame(host, 4, true, GameStateEnum.LOBBY);
    Long gameId = game.getId();

    Participation p1 = createParticipation(host, game, true);
    Participation p2 = createParticipation(player2, game, false);
    Participation p3 = createParticipation(player3, game, false);

    List<CardType> cardTypes = List.of(mock(CardType.class));

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(List.of(p1, p2, p3));
    when(tipoCartaRepository.findAll()).thenReturn(cardTypes);
    when(partidaRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // WHEN
    partidaService.startGame(HOST_EMAIL, gameId);

    // THEN
    verify(gameStateManager).createGame(eq(gameId), anyList(), eq(cardTypes));
    verify(publicGamesEvents, never()).gameRemoved(anyLong());
    verify(publicGamesEvents).gameStarted(gameId);
    verify(publicGamesEvents).roundPhase(gameId, 1, "SHUFFLING");
  }

    // ──────────────────────────────────────────────────
  // TESTS: getMyHand
  // ──────────────────────────────────────────────────

  @Test
  void getMyHandReturnsPlayerHandCorrectly() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    CardType goldSevenType = createCardType("gold-7", CardCategory.NUMERO, Suit.AMARILLO, 7, "Gold seven");
    CardType thiefType = createCardType("thief", CardCategory.LADRON, Suit.NEGRO, null, "Thief");

    Card card1 = createCard(101, goldSevenType);
    Card card2 = createCard(102, thiefType);

    GameState gameState = createGameStateForHand(host, gameId, List.of(card1, card2));

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);

    // WHEN
    HandDTO result = partidaService.getMyHand(HOST_EMAIL, gameId);

    // THEN
    assertNotNull(result);
    assertEquals(gameId, result.gameId());
    assertEquals(2, result.ronda());
    assertEquals(2, result.cartas().size());

    assertEquals(101, result.cartas().get(0).id());
    assertEquals("gold-7", result.cartas().get(0).tipoId());
    assertEquals("NUMERO", result.cartas().get(0).categoria());
    assertEquals("AMARILLO", result.cartas().get(0).palo());
    assertEquals(7, result.cartas().get(0).numero());
    assertEquals("Gold seven", result.cartas().get(0).descripcion());

    assertEquals(102, result.cartas().get(1).id());
    assertEquals("thief", result.cartas().get(1).tipoId());
    assertEquals("LADRON", result.cartas().get(1).categoria());
    assertEquals("NEGRO", result.cartas().get(1).palo());
    assertNull(result.cartas().get(1).numero());
    assertEquals("Thief", result.cartas().get(1).descripcion());
  }

  @Test
  void getMyHandFailsIfGameNotFound() {
    // GIVEN
    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).getGameState(anyLong());
  }

  @Test
  void getMyHandFailsIfGameIsNotInProgress() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en curso", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).getGameState(anyLong());
  }

  @Test
  void getMyHandFailsIfUserNotFound() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(gameStateManager, never()).getGameState(anyLong());
  }

  @Test
  void getMyHandFailsIfGameStateCannotBeLoaded() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(game.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego"));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    assertEquals("Error al obtener el estado del juego", ex.getReason());
  }

  @Test
  void getMyHandFailsIfPlayerDoesNotBelongToGame() {
    // GIVEN
    Player requester = createPlayer(HOST_EMAIL, 99);
    requester.setAlias("outsider");

    Player realPlayer = createPlayer("real@test.com", 1);
    realPlayer.setAlias("real");

    Game game = createGame(realPlayer, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(realPlayer.getId(), realPlayer.getAlias(), 0)))
        .currentRound(Round.builder()
            .roundNumber(1)
            .roundPhase(RoundPhase.REPARTO)
            .hands(List.of())
            .build())
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(requester));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);
    when(jugadorService.findPlayerIndex(any(), eq(99)))
        .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida"));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("El jugador no pertenece a esta partida", ex.getReason());
  }

  @Test
  void getMyHandFailsIfPlayerHandIsMissing() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(3)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(Round.builder()
            .roundNumber(3)
            .roundPhase(RoundPhase.JUEGO)
            .hands(List.of(
                Hand.builder()
                    .playerIndex(1)
                    .cards(List.of())
                    .build()))
            .build())
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("No se encontró la mano del jugador", ex.getReason());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getMyHand — 403 participation validation
  // ──────────────────────────────────────────────────

  @Test
  void getMyHandFailsIfPlayerNotInGame() {
    // GIVEN
    when(participacionService.existsPlayerInGame(anyString(), anyLong())).thenReturn(false);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(PLAYER_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("No perteneces a esta partida", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).getGameState(anyLong());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getTableState
  // ──────────────────────────────────────────────────

  @Test
  void getTableStateReturnsMyHandAndPlayerSummariesCorrectly() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    CardType myType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");
    CardType tableType = createCardType("purple-9", CardCategory.NUMERO, Suit.MORADO, 9, "Purple nine");

    Card myCard1 = createCard(201, myType);
    Card myCard2 = createCard(202, myType);
    Card playedCard = createCard(301, tableType);

    Hand myHand = Hand.builder()
        .playerIndex(0)
        .cards(List.of(myCard1, myCard2))
        .build();

    Hand otherHand = Hand.builder()
        .playerIndex(1)
        .cards(List.of(createCard(401, myType)))
        .build();

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(List.of(
            Play.builder()
                .order(1)
                .playerIndex(1)
                .playedCard(playedCard)
                .build()))
        .build();

    Round currentRound = Round.builder()
        .roundNumber(2)
        .roundPhase(RoundPhase.JUEGO)
        .leader(0)
        .turn(1)
        .bets(Map.of(0, 1, 1, 0))
        .currentTrick(trick)
        .hands(List.of(myHand, otherHand))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(2)
        .players(List.of(
            new PlayerOnGame(host.getId(), host.getAlias(), 0),
            new PlayerOnGame(player2.getId(), player2.getAlias(), 0)))
        .currentRound(currentRound)
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);
    when(gameRules.determineTrickWinner(trick)).thenReturn(trick.getPlays().get(0));

    // WHEN
    TableStateDTO result = partidaService.getTableState(HOST_EMAIL, gameId);

    // THEN
    assertNotNull(result);
    assertEquals(gameId, result.gameId());
    assertEquals(2, result.ronda());
    assertEquals("JUEGO", result.faseRonda());
    assertEquals(1, result.bazaActual());
    assertEquals(1, result.turnoJugadorIndex());
    assertEquals(0, result.liderJugadorIndex());

    assertEquals(2, result.miMano().size());
    assertEquals(201, result.miMano().get(0).id());
    assertEquals(202, result.miMano().get(1).id());

    assertNotNull(result.winningCard());
    assertEquals(301, result.winningCard().id());
    assertEquals(1, result.winningPlayerIndex());
    assertEquals("player2", result.winningPlayerAlias());

    assertEquals(2, result.jugadores().size());

    PlayerTableStateDTO me = result.jugadores().get(0);
    assertEquals(host.getId(), me.jugadorId());
    assertEquals("host", me.alias());
    assertEquals(0, me.jugadorIndex());
    assertEquals(2, me.cartasRestantes());
    assertEquals(1, me.apuesta());
    assertTrue(me.esYo());
    assertFalse(me.esTurno());
    assertNull(me.cartaEnMesa());

    PlayerTableStateDTO other = result.jugadores().get(1);
    assertEquals(player2.getId(), other.jugadorId());
    assertEquals("player2", other.alias());
    assertEquals(1, other.jugadorIndex());
    assertEquals(1, other.cartasRestantes());
    assertEquals(0, other.apuesta());
    assertFalse(other.esYo());
    assertTrue(other.esTurno());
    assertNotNull(other.cartaEnMesa());
    assertEquals(301, other.cartaEnMesa().id());
    assertEquals("purple-9", other.cartaEnMesa().tipoId());
  }

  @Test
  void getTableStateFailsIfPlayerHandIsMissing() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(Round.builder()
            .roundNumber(1)
            .roundPhase(RoundPhase.REPARTO)
            .hands(List.of(
                Hand.builder()
                    .playerIndex(3)
                    .cards(List.of())
                    .build()))
            .build())
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getTableState(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("No se encontró la mano del jugador", ex.getReason());
  }

  @Test
  void getTableStateFailsIfGameStateIsNull() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(game.getId()))
        .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego"));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getTableState(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    assertEquals("Error al obtener el estado del juego", ex.getReason());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getTableState — 403 participation validation
  // ──────────────────────────────────────────────────

  @Test
  void getTableStateFailsIfPlayerNotInGame() {
    // GIVEN
    when(participacionService.existsPlayerInGame(anyString(), anyLong())).thenReturn(false);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getTableState(PLAYER_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("No perteneces a esta partida", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).getGameState(anyLong());
  }

  // Tests de carta ganadora C1.10
  @Test
  void getTableStateReturnsNullWinningCardWhenNoCurrentTrick() {
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    CardType cardType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.JUEGO)
        .leader(0)
        .turn(0)
        .bets(Map.of(0, 0))
        .currentTrick(null)
        .hands(List.of(
            Hand.builder()
                .playerIndex(0)
                .cards(List.of(createCard(101, cardType)))
                .build()
        ))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(currentRound)
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);

    TableStateDTO result = partidaService.getTableState(HOST_EMAIL, gameId);

    assertNull(result.winningCard());
    assertNull(result.winningPlayerIndex());
    assertNull(result.winningPlayerAlias());

    verify(gameRules, never()).determineTrickWinner(any());
  }

  @Test
  void getTableStateReturnsNullWinningCardWhenCurrentTrickHasNoPlays() {
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    CardType cardType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(List.of())
        .build();

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.JUEGO)
        .leader(0)
        .turn(0)
        .bets(Map.of(0, 0))
        .currentTrick(trick)
        .hands(List.of(
            Hand.builder()
                .playerIndex(0)
                .cards(List.of(createCard(101, cardType)))
                .build()
        ))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(currentRound)
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);

    TableStateDTO result = partidaService.getTableState(HOST_EMAIL, gameId);

    assertNull(result.winningCard());
    assertNull(result.winningPlayerIndex());
    assertNull(result.winningPlayerAlias());

    verify(gameRules, never()).determineTrickWinner(any());
  }

  @Test
  void getTableStateReturnsCurrentWinningCardWhenTrickHasPlays() {
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Game game = createGame(host, 4, false, GameStateEnum.EN_CURSO);
    Long gameId = game.getId();

    CardType greenFiveType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");
    CardType blackTwoType = createCardType("black-2", CardCategory.NUMERO, Suit.NEGRO, 2, "Black two");

    Card hostCard = createCard(101, greenFiveType);
    Card winningCard = createCard(202, blackTwoType);

    Play hostPlay = Play.builder()
        .order(0)
        .playerIndex(0)
        .playedCard(hostCard)
        .build();

    Play winningPlay = Play.builder()
        .order(1)
        .playerIndex(1)
        .playedCard(winningCard)
        .build();

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(List.of(hostPlay, winningPlay))
        .build();

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.JUEGO)
        .leader(0)
        .turn(1)
        .bets(Map.of(0, 0, 1, 1))
        .currentTrick(trick)
        .hands(List.of(
            Hand.builder()
                .playerIndex(0)
                .cards(List.of(createCard(301, greenFiveType)))
                .build(),
            Hand.builder()
                .playerIndex(1)
                .cards(List.of(createCard(302, greenFiveType)))
                .build()
        ))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(
            new PlayerOnGame(host.getId(), host.getAlias(), 0),
            new PlayerOnGame(player2.getId(), player2.getAlias(), 0)
        ))
        .currentRound(currentRound)
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGameState(gameId)).thenReturn(gameState);
    when(gameRules.determineTrickWinner(trick)).thenReturn(winningPlay);

    TableStateDTO result = partidaService.getTableState(HOST_EMAIL, gameId);

    assertNotNull(result.winningCard());
    assertEquals(202, result.winningCard().id());
    assertEquals("black-2", result.winningCard().tipoId());
    assertEquals("NUMERO", result.winningCard().categoria());
    assertEquals("NEGRO", result.winningCard().palo());
    assertEquals(2, result.winningCard().numero());

    assertEquals(1, result.winningPlayerIndex());
    assertEquals("player2", result.winningPlayerAlias());

    verify(gameRules).determineTrickWinner(trick);
  }

  // End tests carta ganadora C1.10

  private CardType createCardType(String id, CardCategory category, Suit suit, Integer number, String description) {
    return CardType.builder()
        .id(id)
        .category(category)
        .suit(suit)
        .number(number)
        .description(description)
        .build();
  }

  private Card createCard(Integer id, CardType cardType) {
    return Card.builder()
        .id(id)
        .cardType(cardType)
        .build();
  }

  private GameState createGameStateForHand(Player player, Long gameId, List<Card> cards) {
    Hand hand = Hand.builder()
        .playerIndex(0)
        .cards(cards)
        .build();

    Round round = Round.builder()
        .roundNumber(2)
        .roundPhase(RoundPhase.REPARTO)
        .leader(0)
        .turn(0)
        .hands(List.of(hand))
        .build();

    return GameState.builder()
        .gameId(gameId)
        .roundNumber(2)
        .players(List.of(new PlayerOnGame(player.getId(), player.getAlias(), 0)))
        .currentRound(round)
        .build();
  }

  private Player createHost() {
    Player anfitrion = new Player();
    anfitrion.setId(1);
    anfitrion.setEmail(HOST_EMAIL);
    return anfitrion;
  }

  private Player createPlayer(String email, int id) {
    Player jugador = new Player();
    jugador.setId(id);
    jugador.setEmail(email);
    return jugador;
  }

  private Participation createParticipation(Player jugador, Game partida, boolean esAnfitrion) {
    Participation participacion = Participation.builder()
        .player(jugador)
        .game(partida)
        .isHost(esAnfitrion)
        .build();
    participacion.setId(new ParticipationId(jugador.getId(), partida.getId()));
    return participacion;
  }

  private Game createGame(Player anfitrion, Integer maxJugadores, boolean esPrivada, GameStateEnum lobby) {
    Long partidaId = PARTIDA_ID;
    Game partida = Game.builder()
        .maxJugadores(maxJugadores)
        .numRondas(10)
        .esPrivada(esPrivada)
        .estado(lobby)
        .anfitrion(anfitrion)
        .build();
    partida.setId(partidaId);
    return partida;
  }

  private record JoinSetup(String email, Player jugador, Player anfitrion, Game partida, Participation existente) {
  }

  private JoinSetup prepareJoinSetup(boolean privada) {
    String email = PLAYER_EMAIL;
    Player jugador = createPlayer(email, 2);
    Player anfitrion = createHost();

    Game partida = createGame(anfitrion, 4, privada, GameStateEnum.LOBBY);
    Long partidaId = partida.getId();

    Participation existente = createParticipation(anfitrion, partida, true);
    partida.setParticipations(java.util.List.of(existente));

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipationId.class))).thenReturn(false);
    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participation.class));
    when(participacionService.findAllByPartidaId(partidaId)).thenReturn(java.util.List.of(existente));

    return new JoinSetup(email, jugador, anfitrion, partida, existente);
  }
}
