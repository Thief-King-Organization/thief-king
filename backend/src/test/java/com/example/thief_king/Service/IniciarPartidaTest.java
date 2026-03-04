package com.example.thief_king.service;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.lobby.ParticipacionId;
import com.example.thief_king.model.entity.partida.EstadoJuego;
import com.example.thief_king.model.entity.partida.Partida;
import com.example.thief_king.model.entity.partida.TipoCarta;
import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.model.enums.EstadoPartida;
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
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IniciarPartidaTest {

  @Mock
  private PartidaRepository partidaRepository;

  @Mock
  private JugadorService jugadorService;

  @Mock
  private ParticipacionService participacionService;

  @Mock
  private GameEventPublisher gameEventPublisher;

  @Spy
  private PartidaMapper partidaMapper;

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private TipoCartaRepository tipoCartaRepository;

  @InjectMocks
  private PartidaService partidaService;

  private static final String HOST_EMAIL = "host@test.com";
  private static final String PLAYER_EMAIL = "player@test.com";
  private static final Long PARTIDA_ID = 100L;

  @Test
  void iniciarPartidaExitosamente() {
    // GIVEN
    Jugador anfitrion = crearJugador(HOST_EMAIL, 1);
    Jugador player2 = crearJugador(PLAYER_EMAIL, 2);
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);

    Participacion p1 = crearParticipacion(anfitrion, partida, true);
    Participacion p2 = crearParticipacion(player2, partida, false);

    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.findAllByPartidaId(PARTIDA_ID)).thenReturn(List.of(p1, p2));
    when(tipoCartaRepository.findAll()).thenReturn(List.of(new TipoCarta()));
    when(gameStateManager.crearJuego(anyLong(), any(), any())).thenReturn(
        EstadoJuego.builder().partidaId(PARTIDA_ID).build());

    // WHEN
    partidaService.iniciarPartida(HOST_EMAIL, PARTIDA_ID);

    // THEN
    ArgumentCaptor<Partida> captor = ArgumentCaptor.forClass(Partida.class);
    verify(partidaRepository).save(captor.capture());
    Partida saved = captor.getValue();

    assertEquals(EstadoPartida.EN_CURSO, saved.getEstado());
    assertEquals(1, saved.getRondaActual());
    assertEquals(0, saved.getTurnoActual());

    verify(gameStateManager).crearJuego(eq(PARTIDA_ID), any(), any());
    verify(gameEventPublisher).gameRemoved(PARTIDA_ID);
    verify(gameEventPublisher).gameStarted(PARTIDA_ID);
  }

  @Test
  void iniciarPartidaPrivadaNoEmiteGameRemoved() {
    // GIVEN
    Jugador anfitrion = crearJugador(HOST_EMAIL, 1);
    Jugador player2 = crearJugador(PLAYER_EMAIL, 2);
    Partida partida = crearPartida(anfitrion, 4, true, EstadoPartida.LOBBY);

    Participacion p1 = crearParticipacion(anfitrion, partida, true);
    Participacion p2 = crearParticipacion(player2, partida, false);

    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.findAllByPartidaId(PARTIDA_ID)).thenReturn(List.of(p1, p2));
    when(tipoCartaRepository.findAll()).thenReturn(List.of(new TipoCarta()));
    when(gameStateManager.crearJuego(anyLong(), any(), any())).thenReturn(
        EstadoJuego.builder().partidaId(PARTIDA_ID).build());

    // WHEN
    partidaService.iniciarPartida(HOST_EMAIL, PARTIDA_ID);

    // THEN
    verify(gameEventPublisher, never()).gameRemoved(any());
    verify(gameEventPublisher).gameStarted(PARTIDA_ID);
  }

  @Test
  void iniciarPartidaFallaPartidaNoEncontrada() {
    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  @Test
  void iniciarPartidaFallaNoEstaEnLobby() {
    Jugador anfitrion = crearJugador(HOST_EMAIL, 1);
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.EN_CURSO);

    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  @Test
  void iniciarPartidaFallaNoEsAnfitrion() {
    Jugador anfitrion = crearJugador(HOST_EMAIL, 1);
    Jugador intruder = crearJugador("intruder@test.com", 99);
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);

    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail("intruder@test.com")).thenReturn(Optional.of(intruder));

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida("intruder@test.com", PARTIDA_ID));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("Solo el anfitrión puede iniciar la partida", ex.getReason());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  @Test
  void iniciarPartidaFallaMenosDe2Jugadores() {
    Jugador anfitrion = crearJugador(HOST_EMAIL, 1);
    Partida partida = crearPartida(anfitrion, 4, false, EstadoPartida.LOBBY);
    Participacion p1 = crearParticipacion(anfitrion, partida, true);

    when(partidaRepository.findById(PARTIDA_ID)).thenReturn(Optional.of(partida));
    when(jugadorService.getJugadorByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participacionService.findAllByPartidaId(PARTIDA_ID)).thenReturn(List.of(p1));

    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> partidaService.iniciarPartida(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Se necesitan al menos 2 jugadores", ex.getReason());
    verify(gameStateManager, never()).crearJuego(any(), any(), any());
  }

  private Jugador crearJugador(String email, int id) {
    Jugador jugador = new Jugador();
    jugador.setId(id);
    jugador.setEmail(email);
    jugador.setAlias("alias_" + id);
    return jugador;
  }

  private Partida crearPartida(Jugador anfitrion, Integer maxJugadores, boolean esPrivada, EstadoPartida estado) {
    Partida partida = Partida.builder()
        .maxJugadores(maxJugadores)
        .esPrivada(esPrivada)
        .estado(estado)
        .anfitrion(anfitrion)
        .build();
    partida.setId(PARTIDA_ID);
    return partida;
  }

  private Participacion crearParticipacion(Jugador jugador, Partida partida, boolean esAnfitrion) {
    Participacion p = Participacion.builder()
        .jugador(jugador)
        .partida(partida)
        .esAnfitrion(esAnfitrion)
        .build();
    p.setId(new ParticipacionId(jugador.getId(), partida.getId()));
    return p;
  }
}
