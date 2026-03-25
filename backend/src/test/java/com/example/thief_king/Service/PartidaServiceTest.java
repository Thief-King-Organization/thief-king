package com.example.thief_king.service;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.lobby.ParticipacionId;
import com.example.thief_king.model.entity.partida.Baza;
import com.example.thief_king.model.entity.partida.Carta;
import com.example.thief_king.model.entity.partida.EstadoJuego;
import com.example.thief_king.model.entity.partida.Jugada;
import com.example.thief_king.model.entity.partida.Mano;
import com.example.thief_king.model.entity.partida.Partida;
import com.example.thief_king.model.entity.partida.Ronda;
import com.example.thief_king.model.entity.partida.TipoCarta;
import com.example.thief_king.model.entity.records.JugadorEnPartida;
import com.example.thief_king.model.enums.CategoriaCarta;
import com.example.thief_king.model.enums.EstadoPartida;
import com.example.thief_king.model.enums.FaseRonda;
import com.example.thief_king.model.enums.Palo;
import com.example.thief_king.repository.PartidaRepository;
import com.example.thief_king.repository.TipoCartaRepository;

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
  private PartidaRepository partidaRepository;

  @Mock
  private JugadorService jugadorService;

  @Mock
  private ParticipacionService participacionService;

  @Mock
  private GameEventPublisher publicGamesEvents;

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private TipoCartaRepository tipoCartaRepository;

  @Spy
  private PartidaMapper partidaMapper;

  @InjectMocks
  private PartidaService partidaService;

  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String HOST_EMAIL = "host@test.com";
  private static final Long PARTIDA_ID = 100L;
  private static final String VALID_CODE_10 = "ABCDEFGHIJ";

  @Test
  void createPartidaPublicaCorrectly() {
    // GIVEN
    CrearPartidaDTO dto = new CrearPartidaDTO(4, false);
    Jugador anfitrion = createHost();
    String email = anfitrion.getEmail();
    Long expectedPartidaId = PARTIDA_ID;

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertNotNull(partidaId);
    assertEquals(expectedPartidaId, partidaId);

    ArgumentCaptor<Partida> partidaCaptor = ArgumentCaptor.forClass(Partida.class);
    verify(partidaRepository).save(partidaCaptor.capture());
    Partida savedPartida = partidaCaptor.getValue();

    assertEquals(4, savedPartida.getMaxJugadores());
    assertFalse(savedPartida.getEsPrivada());
    assertNull(savedPartida.getCodigo());
    assertEquals(EstadoPartida.LOBBY, savedPartida.getEstado());

    ArgumentCaptor<Participacion> participacionCaptor = ArgumentCaptor.forClass(Participacion.class);
    verify(participacionService).save(participacionCaptor.capture());
    Participacion savedParticipacion = participacionCaptor.getValue();

    assertEquals(anfitrion, savedParticipacion.getJugador());
    assertEquals(expectedPartidaId, savedParticipacion.getPartida().getId());
    assertTrue(savedParticipacion.getEsAnfitrion());
  }

  @Test
  void createPartidaPrivadaGeneratesCode() {
    // GIVEN

    CrearPartidaDTO dto = new CrearPartidaDTO(2, true);
    Jugador anfitrion = createHost();
    String email = anfitrion.getEmail();
    Long partidaId = PARTIDA_ID;

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));
    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(partidaId);
      return p;
    });

    // WHEN
    partidaService.crearPartida(email, dto);

    // THEN
    ArgumentCaptor<Partida> captor = ArgumentCaptor.forClass(Partida.class);
    verify(partidaRepository).save(captor.capture());
    Partida savedPartida = captor.getValue();

    assertTrue(savedPartida.getEsPrivada());
    assertNotNull(savedPartida.getCodigo());
    assertEquals(10, savedPartida.getCodigo().length());
  }

  @Test
  void createPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(4, false);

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
    CrearPartidaDTO dto = new CrearPartidaDTO(4, false);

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
    CrearPartidaDTO dto = new CrearPartidaDTO(4, false);
    Jugador anfitrion = createHost();
    String email = anfitrion.getEmail();

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));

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
  }

  @Test
  void createPartidaPrivadaNoEmiteEventoCreated() {
    // GIVEN
    Long expectedPartidaId = PARTIDA_ID;
    CrearPartidaDTO dto = new CrearPartidaDTO(2, true);

    Jugador anfitrion = createHost();
    String email = anfitrion.getEmail();

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));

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

    ArgumentCaptor<Participacion> captor = ArgumentCaptor.forClass(Participacion.class);
    verify(participacionService).save(captor.capture());
    Participacion saved = captor.getValue();

    assertEquals(s.jugador(), saved.getJugador());
    assertEquals(s.partida(), saved.getPartida());
    assertFalse(saved.getEsAnfitrion());

    verify(publicGamesEvents).playerJoined(any(PublicGameDTO.class));
  }

  @Test
  void joinPartidaPrivadaCorrectly() {
    String validCode = VALID_CODE_10;
    JoinSetup s = prepareJoinSetup(true);
    when(partidaRepository.findByCodigo(validCode)).thenReturn(Optional.of(s.partida()));

    partidaService.unirseAPartidaPrivada(s.email(), validCode);

    ArgumentCaptor<Participacion> captor = ArgumentCaptor.forClass(Participacion.class);
    verify(participacionService).save(captor.capture());
  }

  @Test
  void joinPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";

    Jugador jugador = createPlayer(email, 2);
    Jugador anfitrion = createHost();
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long partidaId = partida.getId();
    partida.setParticipaciones(java.util.List.of());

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

    Jugador jugador = createPlayer(email, 2);

    Jugador anfitrion = createHost();

    Partida partida = createGame(anfitrion, 2, false, EstadoPartida.LOBBY);
    Long partidaId = partida.getId();

    Participacion p1 = Participacion.builder().id(new ParticipacionId(1, partidaId)).build();
    Participacion p2 = Participacion.builder().id(new ParticipacionId(3, partidaId)).build();
    partida.setParticipaciones(java.util.List.of(p1, p2));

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

    Jugador jugador = createPlayer(email, 2);
    Jugador anfitrion = createHost();
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.EN_CURSO);
    Long partidaId = partida.getId();
    partida.setParticipaciones(java.util.List.of());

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
        () -> partidaService.abandonarPartida(email, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());
    verify(participacionService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaFailsIfPlayerNotFound() {
    // GIVEN
    Jugador anfitrion = createHost();
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);

    when(partidaRepository.findById(partida.getId())).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.empty());

    Long gameId = partida.getId();

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.abandonarPartida(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());
    verify(participacionService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaFailsIfPlayerNotInGame() {
    // GIVEN
    Jugador anfitrion = createHost();
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    Jugador jugador = createPlayer(PLAYER_EMAIL, 2);

    when(partidaRepository.findById(partida.getId())).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(false);

    Long gameId = partida.getId();

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.abandonarPartida(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("No estás en esta partida", ex.getReason());
    verify(participacionService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaLastPlayerDeletesPublicGame() {
    // GIVEN
    Jugador anfitrion = createHost();
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(0L);

    // WHEN
    partidaService.abandonarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipacionId.class));
    verify(participacionService).flush();
    verify(partidaRepository).delete(partida);
    verify(publicGamesEvents).gameRemoved(gameId);
    verify(publicGamesEvents, never()).playerLeft(any());
    verify(publicGamesEvents, never()).lobbyUpdated(anyLong(), any());
  }

  @Test
  void abandonarPartidaLastPlayerDeletesPrivateGameNoEvent() {
    // GIVEN
    Jugador anfitrion = createHost();
    Partida partida = createGame(anfitrion, 4, true, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(0L);

    // WHEN
    partidaService.abandonarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(partidaRepository).delete(partida);
    verify(publicGamesEvents, never()).gameRemoved(anyLong());
    verify(publicGamesEvents, never()).playerLeft(any());
  }

  @Test
  void abandonarPartidaNonHostPublicEmitsPlayerLeft() {
    // GIVEN
    Jugador anfitrion = createHost();
    Jugador jugador = createPlayer(PLAYER_EMAIL, 2);
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(1L);
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of());

    // WHEN
    partidaService.abandonarPartida(PLAYER_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipacionId.class));
    verify(partidaRepository, never()).delete(any());

    verify(publicGamesEvents).playerLeft(any(PublicGameDTO.class));
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  @Test
  void abandonarPartidaNonHostPrivateNoPlayerLeftEvent() {
    // GIVEN
    Jugador anfitrion = createHost();
    Jugador jugador = createPlayer(PLAYER_EMAIL, 2);
    Partida partida = createGame(anfitrion, 4, true, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(1L);
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of());

    // WHEN
    partidaService.abandonarPartida(PLAYER_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipacionId.class));
    verify(partidaRepository, never()).delete(any());

    verify(publicGamesEvents, never()).playerLeft(any());
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  @Test
  void abandonarPartidaHostLeavesReassignsHost() {
    // GIVEN
    Jugador anfitrion = createHost();
    Jugador jugador2 = createPlayer(PLAYER_EMAIL, 2);
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    Participacion newHostParticipacion = createParticipation(jugador2, partida, false);

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(true);
    when(participacionService.countByPartidaId(gameId)).thenReturn(1L);
    when(participacionService.findFirstByPartidaId(gameId)).thenReturn(newHostParticipacion);
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of(newHostParticipacion));

    // WHEN
    partidaService.abandonarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(participacionService).deleteById(any(ParticipacionId.class));

    assertTrue(newHostParticipacion.getEsAnfitrion());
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
    Jugador anfitrion1 = createHost();
    anfitrion1.setAlias("host1");
    Jugador anfitrion2 = createPlayer("other@test.com", 3);
    anfitrion2.setAlias("host2");

    Partida partida1 = createGame(anfitrion1, 4, false, EstadoPartida.LOBBY);
    partida1.setId(1L);
    partida1.setParticipaciones(java.util.List.of(
        createParticipation(anfitrion1, partida1, true)));

    Partida partida2 = createGame(anfitrion2, 6, false, EstadoPartida.LOBBY);
    partida2.setId(2L);
    partida2.setParticipaciones(java.util.List.of(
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
    Jugador anfitrion = createHost();
    anfitrion.setAlias("kingThief");

    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    partida.setId(42L);

    Participacion p1 = createParticipation(anfitrion, partida, true);
    Jugador jugador2 = createPlayer(PLAYER_EMAIL, 2);
    Participacion p2 = createParticipation(jugador2, partida, false);
    partida.setParticipaciones(java.util.List.of(p1, p2));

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
    Jugador anfitrion = createHost();
    anfitrion.setAlias("lobbyHost");
    Partida partida = createGame(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    Participacion participacion = createParticipation(anfitrion, partida, true);

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of(participacion));

    // WHEN
    LobbyDTO result = partidaService.getLobbyData(gameId);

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
    when(partidaRepository.findById(gameId)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getLobbyData(gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());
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
        () -> partidaService.iniciarPartida(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());

    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
    verify(publicGamesEvents, never()).gameStarted(anyLong());
  }

  @Test
  void startGameFailsIfGameIsNotInLobbyState() {
    // GIVEN
    Jugador host = createHost();
    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfUserNotFound() {
    // GIVEN
    Jugador host = createHost();
    Partida game = createGame(host, 4, false, EstadoPartida.LOBBY);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfRequesterIsNotHost() {
    // GIVEN
    Jugador host = createHost();
    Jugador player = createPlayer(PLAYER_EMAIL, 2);
    Partida game = createGame(host, 4, false, EstadoPartida.LOBBY);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(player));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(PLAYER_EMAIL, game.getId()));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("Solo el anfitrión puede iniciar la partida", ex.getReason());

    verify(participacionService, never()).findAllByPartidaId(anyLong());
    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfThereAreLessThanThreePlayers() {
    // GIVEN
    Jugador host = createHost();
    Jugador player = createPlayer(PLAYER_EMAIL, 2);
    Partida game = createGame(host, 4, false, EstadoPartida.LOBBY);

    Participacion p1 = createParticipation(host, game, true);
    Participacion p2 = createParticipation(player, game, false);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participacionService.findAllByPartidaId(game.getId())).thenReturn(List.of(p1, p2));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Se necesitan al menos 3 jugadores", ex.getReason());

    verify(partidaRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
    verify(publicGamesEvents, never()).gameStarted(anyLong());
  }

  @Test
  void startPublicGameSuccessfully() {
    // GIVEN
    Jugador host = createHost();
    host.setAlias("host");

    Jugador player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Jugador player3 = createPlayer("player3@test.com", 3);
    player3.setAlias("player3");

    Partida game = createGame(host, 4, false, EstadoPartida.LOBBY);
    Long gameId = game.getId();

    Participacion p1 = createParticipation(host, game, true);
    Participacion p2 = createParticipation(player2, game, false);
    Participacion p3 = createParticipation(player3, game, false);

    List<Participacion> participations = List.of(p1, p2, p3);
    List<TipoCarta> cardTypes = List.of(mock(TipoCarta.class), mock(TipoCarta.class));

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(participations);
    when(tipoCartaRepository.findAll()).thenReturn(cardTypes);
    when(partidaRepository.save(any(Partida.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // WHEN
    partidaService.iniciarPartida(HOST_EMAIL, gameId);

    // THEN
    assertEquals(EstadoPartida.EN_CURSO, game.getEstado());
    assertEquals(1, game.getRondaActual());
    assertEquals(0, game.getTurnoActual());

    verify(partidaRepository).save(game);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<JugadorEnPartida>> playersCaptor = ArgumentCaptor.forClass(List.class);
    ArgumentCaptor<List<TipoCarta>> cardTypesCaptor = ArgumentCaptor.forClass(List.class);

    verify(gameStateManager).crearJuego(eq(gameId), playersCaptor.capture(), cardTypesCaptor.capture());

    List<JugadorEnPartida> playersInGame = playersCaptor.getValue();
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
    Jugador host = createHost();
    host.setAlias("host");

    Jugador player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Jugador player3 = createPlayer("player3@test.com", 3);
    player3.setAlias("player3");

    Partida game = createGame(host, 4, true, EstadoPartida.LOBBY);
    Long gameId = game.getId();

    Participacion p1 = createParticipation(host, game, true);
    Participacion p2 = createParticipation(player2, game, false);
    Participacion p3 = createParticipation(player3, game, false);

    List<TipoCarta> cardTypes = List.of(mock(TipoCarta.class));

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participacionService.findAllByPartidaId(gameId)).thenReturn(List.of(p1, p2, p3));
    when(tipoCartaRepository.findAll()).thenReturn(cardTypes);
    when(partidaRepository.save(any(Partida.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // WHEN
    partidaService.iniciarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(gameStateManager).crearJuego(eq(gameId), anyList(), eq(cardTypes));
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
    Jugador host = createHost();
    host.setAlias("host");

    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);
    Long gameId = game.getId();

    TipoCarta goldSevenType = createCardType("gold-7", CategoriaCarta.NUMERO, Palo.AMARILLO, 7, "Gold seven");
    TipoCarta thiefType = createCardType("thief", CategoriaCarta.LADRON, Palo.NEGRO, null, "Thief");

    Carta card1 = createCard(101, goldSevenType);
    Carta card2 = createCard(102, thiefType);

    EstadoJuego gameState = createGameStateForHand(host, gameId, List.of(card1, card2));

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.obtenerJuego(gameId)).thenReturn(gameState);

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
    verify(gameStateManager, never()).obtenerJuego(anyLong());
  }

  @Test
  void getMyHandFailsIfGameIsNotInProgress() {
    // GIVEN
    Jugador host = createHost();
    Partida game = createGame(host, 4, false, EstadoPartida.LOBBY);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en curso", ex.getReason());

    verify(jugadorService, never()).getJugadorByEmail(anyString());
    verify(gameStateManager, never()).obtenerJuego(anyLong());
  }

  @Test
  void getMyHandFailsIfUserNotFound() {
    // GIVEN
    Jugador host = createHost();
    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(gameStateManager, never()).obtenerJuego(anyLong());
  }

  @Test
  void getMyHandFailsIfGameStateCannotBeLoaded() {
    // GIVEN
    Jugador host = createHost();
    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.obtenerJuego(game.getId())).thenReturn(null);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    assertEquals("Error al obtener el estado del juego", ex.getReason());
  }

  @Test
  void getMyHandFailsIfPlayerDoesNotBelongToGame() {
    // GIVEN
    Jugador requester = createPlayer(HOST_EMAIL, 99);
    requester.setAlias("outsider");

    Jugador realPlayer = createPlayer("real@test.com", 1);
    realPlayer.setAlias("real");

    Partida game = createGame(realPlayer, 4, false, EstadoPartida.EN_CURSO);
    Long gameId = game.getId();

    EstadoJuego gameState = EstadoJuego.builder()
        .partidaId(gameId)
        .numeroRonda(1)
        .jugadores(List.of(new JugadorEnPartida(realPlayer.getId(), realPlayer.getAlias(), 0)))
        .rondaActual(Ronda.builder()
            .numero(1)
            .fase(FaseRonda.REPARTO)
            .manos(List.of())
            .build())
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(requester));
    when(gameStateManager.obtenerJuego(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("No perteneces a esta partida", ex.getReason());
  }

  @Test
  void getMyHandFailsIfPlayerHandIsMissing() {
    // GIVEN
    Jugador host = createHost();
    host.setAlias("host");

    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);
    Long gameId = game.getId();

    EstadoJuego gameState = EstadoJuego.builder()
        .partidaId(gameId)
        .numeroRonda(3)
        .jugadores(List.of(new JugadorEnPartida(host.getId(), host.getAlias(), 0)))
        .rondaActual(Ronda.builder()
            .numero(3)
            .fase(FaseRonda.JUEGO)
            .manos(List.of(
                Mano.builder()
                    .jugadorIndex(1)
                    .cartas(List.of())
                    .build()))
            .build())
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.obtenerJuego(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getMyHand(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("No se encontró la mano del jugador", ex.getReason());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getTableState
  // ──────────────────────────────────────────────────

  @Test
  void getTableStateReturnsMyHandAndPlayerSummariesCorrectly() {
    // GIVEN
    Jugador host = createHost();
    host.setAlias("host");

    Jugador player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);
    Long gameId = game.getId();

    TipoCarta myType = createCardType("green-5", CategoriaCarta.NUMERO, Palo.VERDE, 5, "Green five");
    TipoCarta tableType = createCardType("purple-9", CategoriaCarta.NUMERO, Palo.MORADO, 9, "Purple nine");

    Carta myCard1 = createCard(201, myType);
    Carta myCard2 = createCard(202, myType);
    Carta playedCard = createCard(301, tableType);

    Mano myHand = Mano.builder()
        .jugadorIndex(0)
        .cartas(List.of(myCard1, myCard2))
        .build();

    Mano otherHand = Mano.builder()
        .jugadorIndex(1)
        .cartas(List.of(createCard(401, myType)))
        .build();

    Baza trick = Baza.builder()
        .turno(1)
        .lider(0)
        .cerrada(false)
        .jugadas(List.of(
            Jugada.builder()
                .orden(1)
                .jugadorIndex(1)
                .cartaJugada(playedCard)
                .build()))
        .build();

    Ronda currentRound = Ronda.builder()
        .numero(2)
        .fase(FaseRonda.JUEGO)
        .lider(0)
        .turno(1)
        .apuestas(Map.of(0, 1, 1, 0))
        .bazaActual(trick)
        .manos(List.of(myHand, otherHand))
        .build();

    EstadoJuego gameState = EstadoJuego.builder()
        .partidaId(gameId)
        .numeroRonda(2)
        .jugadores(List.of(
            new JugadorEnPartida(host.getId(), host.getAlias(), 0),
            new JugadorEnPartida(player2.getId(), player2.getAlias(), 0)))
        .rondaActual(currentRound)
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.obtenerJuego(gameId)).thenReturn(gameState);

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
    Jugador host = createHost();
    host.setAlias("host");

    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);
    Long gameId = game.getId();

    EstadoJuego gameState = EstadoJuego.builder()
        .partidaId(gameId)
        .numeroRonda(1)
        .jugadores(List.of(new JugadorEnPartida(host.getId(), host.getAlias(), 0)))
        .rondaActual(Ronda.builder()
            .numero(1)
            .fase(FaseRonda.REPARTO)
            .manos(List.of(
                Mano.builder()
                    .jugadorIndex(3)
                    .cartas(List.of())
                    .build()))
            .build())
        .build();

    when(partidaRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.obtenerJuego(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getTableState(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("No se encontró la mano del jugador", ex.getReason());
  }

  @Test
  void getTableStateFailsIfGameStateIsNull() {
    // GIVEN
    Jugador host = createHost();
    Partida game = createGame(host, 4, false, EstadoPartida.EN_CURSO);

    when(partidaRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.obtenerJuego(game.getId())).thenReturn(null);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.getTableState(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    assertEquals("Error al obtener el estado del juego", ex.getReason());
  }

    private TipoCarta createCardType(String id, CategoriaCarta category, Palo suit, Integer number, String description) {
    return TipoCarta.builder()
        .id(id)
        .categoria(category)
        .palo(suit)
        .numero(number)
        .descripcion(description)
        .build();
  }

  private Carta createCard(Integer id, TipoCarta cardType) {
    return Carta.builder()
        .id(id)
        .tipoCarta(cardType)
        .build();
  }

  private EstadoJuego createGameStateForHand(Jugador player, Long gameId, List<Carta> cards) {
    Mano hand = Mano.builder()
        .jugadorIndex(0)
        .cartas(cards)
        .build();

    Ronda round = Ronda.builder()
        .numero(2)
        .fase(FaseRonda.REPARTO)
        .lider(0)
        .turno(0)
        .manos(List.of(hand))
        .build();

    return EstadoJuego.builder()
        .partidaId(gameId)
        .numeroRonda(2)
        .jugadores(List.of(new JugadorEnPartida(player.getId(), player.getAlias(), 0)))
        .rondaActual(round)
        .build();
  }

  private Jugador createHost() {
    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);
    anfitrion.setEmail(HOST_EMAIL);
    return anfitrion;
  }

  private Jugador createPlayer(String email, int id) {
    Jugador jugador = new Jugador();
    jugador.setId(id);
    jugador.setEmail(email);
    return jugador;
  }

  private Participacion createParticipation(Jugador jugador, Partida partida, boolean esAnfitrion) {
    Participacion participacion = Participacion.builder()
        .jugador(jugador)
        .partida(partida)
        .esAnfitrion(esAnfitrion)
        .build();
    participacion.setId(new ParticipacionId(jugador.getId(), partida.getId()));
    return participacion;
  }

  private Partida createGame(Jugador anfitrion, Integer maxJugadores, boolean esPrivada, EstadoPartida estado) {
    Long partidaId = PARTIDA_ID;
    Partida partida = Partida.builder()
        .maxJugadores(maxJugadores)
        .esPrivada(esPrivada)
        .estado(estado)
        .anfitrion(anfitrion)
        .build();
    partida.setId(partidaId);
    return partida;
  }

  private record JoinSetup(String email, Jugador jugador, Jugador anfitrion, Partida partida, Participacion existente) {
  }

  private JoinSetup prepareJoinSetup(boolean privada) {
    String email = PLAYER_EMAIL;
    Jugador jugador = createPlayer(email, 2);
    Jugador anfitrion = createHost();

    Partida partida = createGame(anfitrion, 4, privada, EstadoPartida.LOBBY);
    Long partidaId = partida.getId();

    Participacion existente = createParticipation(anfitrion, partida, true);
    partida.setParticipaciones(java.util.List.of(existente));

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(false);
    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));
    when(participacionService.findAllByPartidaId(partidaId)).thenReturn(java.util.List.of(existente));

    return new JoinSetup(email, jugador, anfitrion, partida, existente);
  }
}
