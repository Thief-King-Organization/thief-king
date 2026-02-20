package com.example.thief_king.service;

import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PlayerInLobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.entity.*;
import com.example.thief_king.model.enums.EstadoPartida;
import com.example.thief_king.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class PartidaService {

  private static final String USUARIO_NO_ENCONTRADO = "Usuario no encontrado";
  private static final String PARTIDA_NO_ENCONTRADA = "Partida no encontrada";

  private final PartidaRepository partidaRepository;
  private final JugadorRepository jugadorRepository;
  private final ParticipacionRepository participacionRepository;
  private final GameEventPublisher gameEventPublisher;

  public PartidaService(PartidaRepository partidaRepository, JugadorRepository jugadorRepository,
      ParticipacionRepository participacionRepository, GameEventPublisher gameEventPublisher) {
    this.partidaRepository = partidaRepository;
    this.jugadorRepository = jugadorRepository;
    this.participacionRepository = participacionRepository;
    this.gameEventPublisher = gameEventPublisher;
  }

  @Transactional
  public Long crearPartida(String email, CrearPartidaDTO dto) {
    if (partidaRepository.isJugadorInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }

    Jugador anfitrion = jugadorRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    Partida partida = Partida.builder()
        .maxJugadores(dto.maxJugadores())
        .esPrivada(dto.esPrivada())
        .estado(EstadoPartida.LOBBY)
        .fechaCreacion(LocalDateTime.now())
        .codigo(Boolean.TRUE.equals(dto.esPrivada()) ? generarCodigo() : null)
        .anfitrion(anfitrion)
        .build();

    partida = partidaRepository.save(partida);

    Participacion participacion = Participacion.builder()
        .id(new ParticipacionId(anfitrion.getId(), partida.getId()))
        .jugador(anfitrion)
        .partida(partida)
        .esAnfitrion(true)
        .build();

    participacionRepository.save(participacion);

    if (!Boolean.TRUE.equals(dto.esPrivada())) {
      gameEventPublisher.created(new PublicGameDTO(
          partida.getId(),
          partida.getMaxJugadores(),
          1));
    }
    return partida.getId();
  }

  private String generarCodigo() {
    return UUID.randomUUID().toString().substring(0, 10).toUpperCase();
  }

  @Transactional(readOnly = true)
  public List<PublicGameDTO> findAllPublicGames() {
    List<Partida> publicGames = partidaRepository.findAllPublicGames();
    return publicGames.stream().map(
        p -> new PublicGameDTO(
            p.getId(),
            p.getMaxJugadores(),
            p.getParticipaciones().size()))
        .toList();
  }

  @Transactional
  public void unirseAPartida(String email, Long partidaId) {

    Partida partida = partidaRepository.findById(partidaId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    int jugadoresActuales = partida.getParticipaciones().size();
    Jugador jugador = jugadorRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));
    ParticipacionId participacionId = new ParticipacionId(jugador.getId(), partida.getId());

    errorAlUnirseAPartida(email, partidaId);

    Participacion participacion = Participacion.builder()
        .id(participacionId)
        .jugador(jugador)
        .partida(partida)
        .esAnfitrion(false)
        .build();

    participacionRepository.save(participacion);

    if (!Boolean.TRUE.equals(partida.getEsPrivada())) {
      gameEventPublisher.playerJoined(new PublicGameDTO(
          partida.getId(),
          partida.getMaxJugadores(),
          jugadoresActuales + 1));
    }

    gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
  }

  public void unirseAPartidaPrivada(String email, String codigo) {
    if (partidaRepository.isJugadorInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }

    Partida partida = partidaRepository.findByCodigo(codigo)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código de partida no válido"));

    unirseAPartida(email, partida.getId());
  }

  private void errorAlUnirseAPartida(String email, Long partidaId) {
    
    Partida partida = partidaRepository.findById(partidaId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    int jugadoresActuales = partida.getParticipaciones().size();
    Jugador jugador = jugadorRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));
    ParticipacionId participacionId = new ParticipacionId(jugador.getId(), partida.getId());
    if (partidaRepository.isJugadorInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }
    if (partida.getEstado() != EstadoPartida.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }
    if (jugadoresActuales >= partida.getMaxJugadores()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida está llena");
    }
    if (participacionRepository.existsById(participacionId)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en esta partida");
    }

  }

  @Transactional(readOnly = true)
  public LobbyDTO getLobbyData(Long gameId) {
    Partida partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    return buildLobbyDTO(partida);
  }

  @Transactional
  public void abandonarPartida(String email, Long gameId) {
    Partida partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    Jugador jugador = jugadorRepository.findByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    ParticipacionId participacionId = new ParticipacionId(jugador.getId(), partida.getId());
    if (!participacionRepository.existsById(participacionId)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No estás en esta partida");
    }

    participacionRepository.deleteById(participacionId);
    participacionRepository.flush();

    long remaining = participacionRepository.countByPartidaId(partida.getId());

    if (remaining == 0) {
      partidaRepository.delete(partida);
      if (!Boolean.TRUE.equals(partida.getEsPrivada())) {
        gameEventPublisher.gameRemoved(partida.getId());
      }
    } else {
      if (Boolean.TRUE.equals(jugador.getId().equals(partida.getAnfitrion().getId()))) {
        Participacion newHost = participacionRepository.findFirstByPartidaId(partida.getId());
        if (newHost != null) {
          newHost.setEsAnfitrion(true);
          participacionRepository.save(newHost);
          partida.setAnfitrion(newHost.getJugador());
          partidaRepository.save(partida);
        }
      }

      if (!Boolean.TRUE.equals(partida.getEsPrivada())) {
        gameEventPublisher.playerLeft(new PublicGameDTO(
            partida.getId(),
            partida.getMaxJugadores(),
            (int) remaining));
      }
      gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
    }
  }

  @Transactional(readOnly = true)
  public Long getActiveGameId(String email) {
    return partidaRepository.findActiveGameIdByEmail(email)
        .orElse(null);
  }

  private LobbyDTO buildLobbyDTO(Partida partida) {
    List<PlayerInLobbyDTO> players = participacionRepository.findByPartidaId(partida.getId()).stream()
        .map(p -> new PlayerInLobbyDTO(
            p.getJugador().getAlias(),
            Boolean.TRUE.equals(p.getEsAnfitrion())))
        .toList();

    return new LobbyDTO(
        partida.getId(),
        partida.getMaxJugadores(),
        Boolean.TRUE.equals(partida.getEsPrivada()),
        partida.getCodigo(),
        partida.getEstado().name(),
        partida.getAnfitrion().getAlias(),
        players);
  }
}