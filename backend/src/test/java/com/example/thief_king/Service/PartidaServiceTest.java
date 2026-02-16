package com.example.thief_king.service;

import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.Jugador;
import com.example.thief_king.model.entity.Participacion;
import com.example.thief_king.model.entity.Partida;
import com.example.thief_king.model.enums.EstadoPartida;
import com.example.thief_king.repository.JugadorRepository;
import com.example.thief_king.repository.ParticipacionRepository;
import com.example.thief_king.repository.PartidaRepository;
import com.example.thief_king.service.GameEventPublisher;
import com.example.thief_king.service.PartidaService;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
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
    private JugadorRepository jugadorRepository;

    @Mock
    private ParticipacionRepository participacionRepository;

    @Mock
    private GameEventPublisher publicGamesEvents;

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
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(anfitrion));

        // Simulamos que al guardar se genera el ID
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

        // Verificación con Captor (Estilo AuthServiceTest)
        ArgumentCaptor<Partida> partidaCaptor = ArgumentCaptor.forClass(Partida.class);
        verify(partidaRepository).save(partidaCaptor.capture());
        Partida savedPartida = partidaCaptor.getValue();

        assertEquals(4, savedPartida.getMaxJugadores());
        assertFalse(savedPartida.getEsPrivada());
        assertNull(savedPartida.getCodigo());
        assertEquals(EstadoPartida.LOBBY, savedPartida.getEstado());

        // Verificar Participación
        ArgumentCaptor<Participacion> participacionCaptor = ArgumentCaptor.forClass(Participacion.class);
        verify(participacionRepository).save(participacionCaptor.capture());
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
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(anfitrion));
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
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.empty());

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
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(anfitrion));

        when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
            Partida p = i.getArgument(0);
            p.setId(100L);
            return p;
        });

        when(participacionRepository.save(any(Participacion.class))).thenAnswer(i -> i.getArgument(0));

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
        when(jugadorRepository.findByEmail(email)).thenReturn(Optional.of(anfitrion));

        when(partidaRepository.save(any(Partida.class))).thenAnswer(i -> {
            Partida p = i.getArgument(0);
            p.setId(200L);
            return p;
        });

        when(participacionRepository.save(any(Participacion.class))).thenAnswer(i -> i.getArgument(0));

        // WHEN
        Long partidaId = partidaService.crearPartida(email, dto);

        // THEN
        assertEquals(200L, partidaId);
        verify(publicGamesEvents, never()).created(any());
    }
}