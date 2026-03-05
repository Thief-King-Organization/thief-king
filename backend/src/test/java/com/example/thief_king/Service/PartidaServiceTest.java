package com.example.thief_king.service;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.lobby.ParticipacionId;
import com.example.thief_king.model.entity.partida.Partida;
import com.example.thief_king.model.enums.EstadoPartida;
import com.example.thief_king.repository.PartidaRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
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
    Jugador anfitrion = crearAnfitrion();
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
    Jugador anfitrion = crearAnfitrion();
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
    Jugador anfitrion = crearAnfitrion();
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

    Jugador anfitrion = crearAnfitrion();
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
    JoinSetup s = prepararJoinSetup(false);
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
    JoinSetup s = prepararJoinSetup(true);
    when(partidaRepository.findByCodigo(validCode)).thenReturn(Optional.of(s.partida()));

    partidaService.unirseAPartidaPrivada(s.email(), validCode);

    ArgumentCaptor<Participacion> captor = ArgumentCaptor.forClass(Participacion.class);
    verify(participacionService).save(captor.capture());
  }

  @Test
  void joinPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";

    Jugador jugador = crearJugador(email, 2);
    Jugador anfitrion = crearAnfitrion();
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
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

    Jugador jugador = crearJugador(email, 2);

    Jugador anfitrion = crearAnfitrion();

    Partida partida = crearPartida(anfitrion, 2, false, EstadoPartida.LOBBY);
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

    Jugador jugador = crearJugador(email, 2);
    Jugador anfitrion = crearAnfitrion();
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.EN_CURSO);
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
    Jugador anfitrion = crearAnfitrion();
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);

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
    Jugador anfitrion = crearAnfitrion();
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
    Jugador jugador = crearJugador(PLAYER_EMAIL, 2);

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
    Jugador anfitrion = crearAnfitrion();
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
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
    Jugador anfitrion = crearAnfitrion();
    Partida partida = crearPartida(anfitrion, 4, true, EstadoPartida.LOBBY);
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
    Jugador anfitrion = crearAnfitrion();
    Jugador jugador = crearJugador(PLAYER_EMAIL, 2);
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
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
    Jugador anfitrion = crearAnfitrion();
    Jugador jugador = crearJugador(PLAYER_EMAIL, 2);
    Partida partida = crearPartida(anfitrion, 4, true, EstadoPartida.LOBBY);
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
    Jugador anfitrion = crearAnfitrion();
    Jugador jugador2 = crearJugador(PLAYER_EMAIL, 2);
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    Participacion newHostParticipacion = crearParticipacion(jugador2, partida, false);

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
    Jugador anfitrion1 = crearAnfitrion();
    anfitrion1.setAlias("host1");
    Jugador anfitrion2 = crearJugador("other@test.com", 3);
    anfitrion2.setAlias("host2");

    Partida partida1 = crearPartida(anfitrion1, 4, false, EstadoPartida.LOBBY);
    partida1.setId(1L);
    partida1.setParticipaciones(java.util.List.of(
        crearParticipacion(anfitrion1, partida1, true)));

    Partida partida2 = crearPartida(anfitrion2, 6, false, EstadoPartida.LOBBY);
    partida2.setId(2L);
    partida2.setParticipaciones(java.util.List.of(
        crearParticipacion(anfitrion2, partida2, true)));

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
    Jugador anfitrion = crearAnfitrion();
    anfitrion.setAlias("kingThief");

    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
    partida.setId(42L);

    Participacion p1 = crearParticipacion(anfitrion, partida, true);
    Jugador jugador2 = crearJugador(PLAYER_EMAIL, 2);
    Participacion p2 = crearParticipacion(jugador2, partida, false);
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
    Jugador anfitrion = crearAnfitrion();
    anfitrion.setAlias("lobbyHost");
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
    Long gameId = partida.getId();

    Participacion participacion = crearParticipacion(anfitrion, partida, true);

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

  private Jugador crearAnfitrion() {
    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);
    anfitrion.setEmail(HOST_EMAIL);
    return anfitrion;
  }

  private Jugador crearJugador(String email, int id) {
    Jugador jugador = new Jugador();
    jugador.setId(id);
    jugador.setEmail(email);
    return jugador;
  }

  private Participacion crearParticipacion(Jugador jugador, Partida partida, boolean esAnfitrion) {
    Participacion participacion = Participacion.builder()
        .jugador(jugador)
        .partida(partida)
        .esAnfitrion(esAnfitrion)
        .build();
    participacion.setId(new ParticipacionId(jugador.getId(), partida.getId()));
    return participacion;
  }

  private Partida crearPartida(Jugador anfitrion, Integer maxJugadores, boolean esPrivada, EstadoPartida estado) {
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

  private JoinSetup prepararJoinSetup(boolean privada) {
    String email = PLAYER_EMAIL;
    Jugador jugador = crearJugador(email, 2);
    Jugador anfitrion = crearAnfitrion();

    Partida partida = crearPartida(anfitrion, 4, privada, EstadoPartida.LOBBY);
    Long partidaId = partida.getId();

    Participacion existente = crearParticipacion(anfitrion, partida, true);
    partida.setParticipaciones(java.util.List.of(existente));

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(false);
    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));
    when(participacionService.findAllByPartidaId(partidaId)).thenReturn(java.util.List.of(existente));

    return new JoinSetup(email, jugador, anfitrion, partida, existente);
  }
}
