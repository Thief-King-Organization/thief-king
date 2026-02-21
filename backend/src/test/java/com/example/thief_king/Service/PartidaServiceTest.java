package com.example.thief_king.service;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.model.entity.Participacion;
import com.example.thief_king.model.entity.Partida;
import com.example.thief_king.model.entity.ParticipacionId;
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

  @Test
  void createPartidaPublicaCorrectly() {
    // GIVEN
    String email = "host@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(4, false);
    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);
    anfitrion.setEmail(email);

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(100L);
      return p;
    });

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertNotNull(partidaId);
    assertEquals(100L, partidaId);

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
    assertEquals(100L, savedParticipacion.getPartida().getId());
    assertTrue(savedParticipacion.getEsAnfitrion());
  }

  @Test
  void createPartidaPrivadaGeneratesCode() {
    // GIVEN
    String email = "host@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(2, true);
    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));
    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(200L);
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
    String email = "host@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(4, false);

    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);
    anfitrion.setEmail(email);

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(100L);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertEquals(100L, partidaId);

    ArgumentCaptor<PublicGameDTO> payloadCaptor = ArgumentCaptor.forClass(PublicGameDTO.class);
    verify(publicGamesEvents, times(1)).created(payloadCaptor.capture());

    PublicGameDTO payload = payloadCaptor.getValue();
    assertEquals(100L, payload.id());
    assertEquals(4, payload.maxJugadores());
    assertEquals(1, payload.jugadoresActuales());
  }

  @Test
  void createPartidaPrivadaNoEmiteEventoCreated() {
    // GIVEN
    String email = "host@test.com";
    CrearPartidaDTO dto = new CrearPartidaDTO(2, true);

    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);
    anfitrion.setEmail(email);

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
      Partida p = i.getArgument(0);
      p.setId(200L);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));

    // WHEN
    Long partidaId = partidaService.crearPartida(email, dto);

    // THEN
    assertEquals(200L, partidaId);
    verify(publicGamesEvents, never()).created(any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: unirseAPartida
  // ──────────────────────────────────────────────────

  @Test
  void joinPartidaPublicaCorrectly() {
    // GIVEN
    String email = "player@test.com";
    Long partidaId = 100L;

    Jugador jugador = new Jugador();
    jugador.setId(2);
    jugador.setEmail(email);

    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);

    Partida partida = Partida.builder()
        .maxJugadores(4)
        .esPrivada(false)
        .estado(EstadoPartida.LOBBY)
        .anfitrion(anfitrion)
        .build();
    partida.setId(partidaId);

    Participacion existente = Participacion.builder()
        .id(new ParticipacionId(1, partidaId))
        .jugador(anfitrion)
        .partida(partida)
        .esAnfitrion(true)
        .build();
    partida.setParticipaciones(java.util.List.of(existente));

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(partidaRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(false);
    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));
    when(participacionService.findAllByPartidaId(partidaId)).thenReturn(java.util.List.of(existente));

    // WHEN
    partidaService.unirseAPartidaPublica(email, partidaId);

    // THEN
    ArgumentCaptor<Participacion> captor = ArgumentCaptor.forClass(Participacion.class);
    verify(participacionService).save(captor.capture());
    Participacion saved = captor.getValue();

    assertEquals(jugador, saved.getJugador());
    assertEquals(partida, saved.getPartida());
    assertFalse(saved.getEsAnfitrion());

    ArgumentCaptor<PublicGameDTO> eventCaptor = ArgumentCaptor.forClass(PublicGameDTO.class);
    verify(publicGamesEvents).playerJoined(eventCaptor.capture());
    PublicGameDTO payload = eventCaptor.getValue();
    assertEquals(partidaId, payload.id());
    assertEquals(4, payload.maxJugadores());
    assertEquals(2, payload.jugadoresActuales());
  }

  @Test
  void joinPartidaPrivadaCorrectly() {
    // GIVEN
    String email = "player@test.com";
    Long partidaId = 100L;
    String codigo = "ABC123";

    Jugador jugador = new Jugador();
    jugador.setId(2);
    jugador.setEmail(email);

    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);

    Partida partida = Partida.builder()
        .maxJugadores(4)
        .esPrivada(true)
        .codigo(codigo)
        .estado(EstadoPartida.LOBBY)
        .anfitrion(anfitrion)
        .build();
    partida.setId(partidaId);

    Participacion existente = Participacion.builder()
        .id(new ParticipacionId(1, partidaId))
        .jugador(anfitrion)
        .partida(partida)
        .esAnfitrion(true)
        .build();
    partida.setParticipaciones(java.util.List.of(existente));

    when(partidaRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(partidaRepository.findByCodigo(codigo)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(email)).thenReturn(Optional.of(jugador));
    when(participacionService.existsById(any(ParticipacionId.class))).thenReturn(false);
    doAnswer(i -> i.getArgument(0)).when(participacionService).save(any(Participacion.class));
    when(participacionService.findAllByPartidaId(partidaId)).thenReturn(java.util.List.of(existente));

    // WHEN
    partidaService.unirseAPartidaPrivada(email, codigo);

    // THEN
    ArgumentCaptor<Participacion> captor = ArgumentCaptor.forClass(Participacion.class);
    verify(participacionService).save(captor.capture());
    Participacion saved = captor.getValue();

    assertEquals(jugador, saved.getJugador());
    assertEquals(partida, saved.getPartida());
    assertFalse(saved.getEsAnfitrion());
  }


  @Test
  void joinPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";
    Long partidaId = 100L;

    Jugador jugador = new Jugador();
    jugador.setId(5);
    jugador.setEmail(email);

    Partida partida = Partida.builder()
        .maxJugadores(4)
        .esPrivada(false)
        .estado(EstadoPartida.LOBBY)
        .build();
    partida.setId(partidaId);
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
    String email = "player@test.com";
    Long partidaId = 100L;

    Jugador jugador = new Jugador();
    jugador.setId(2);
    jugador.setEmail(email);

    Jugador anfitrion = new Jugador();
    anfitrion.setId(1);

    Partida partida = Partida.builder()
        .maxJugadores(2)
        .esPrivada(false)
        .estado(EstadoPartida.LOBBY)
        .anfitrion(anfitrion)
        .build();
    partida.setId(partidaId);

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
    String email = "player@test.com";
    Long partidaId = 100L;

    Jugador jugador = new Jugador();
    jugador.setId(2);
    jugador.setEmail(email);

    Partida partida = Partida.builder()
        .maxJugadores(4)
        .esPrivada(false)
        .estado(EstadoPartida.EN_CURSO)
        .build();
    partida.setId(partidaId);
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
}
