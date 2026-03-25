package com.example.thief_king.service;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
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
import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.model.enums.EstadoPartida;
import com.example.thief_king.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class PartidaService {

  private static final String USUARIO_NO_ENCONTRADO = "Usuario no encontrado";
  private static final String PARTIDA_NO_ENCONTRADA = "Partida no encontrada";

  private final PartidaRepository partidaRepository;
  private final JugadorService jugadorService;
  private final ParticipacionService participacionService;
  private final GameEventPublisher gameEventPublisher;
  private final PartidaMapper partidaMapper;
  private final GameStateManager gameStateManager;
  private final TipoCartaRepository tipoCartaRepository;
  private final ScheduledExecutorService roundEventsScheduler = Executors.newSingleThreadScheduledExecutor();

  public PartidaService(PartidaRepository partidaRepository, JugadorService jugadorService,
      ParticipacionService participacionService, GameEventPublisher gameEventPublisher,
      PartidaMapper partidaMapper, GameStateManager gameStateManager,
      TipoCartaRepository tipoCartaRepository) {
    this.partidaRepository = partidaRepository;
    this.jugadorService = jugadorService;
    this.participacionService = participacionService;
    this.gameEventPublisher = gameEventPublisher;
    this.partidaMapper = partidaMapper;
    this.gameStateManager = gameStateManager;
    this.tipoCartaRepository = tipoCartaRepository;
  }

  @Transactional
  public Long crearPartida(String email, CrearPartidaDTO dto) {
    if (partidaRepository.isJugadorInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }

    Jugador anfitrion = jugadorService.getJugadorByEmail(email)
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

    crearParticipacion(anfitrion, partida, true);

    if (!Boolean.TRUE.equals(dto.esPrivada())) {
      gameEventPublisher.created(partidaMapper.toPublicGameDTO(partida, 1));
    }
    return partida.getId();
  }

  @Transactional(readOnly = true)
  public List<PublicGameDTO> findAllPublicGamesInLobbyState() {
    List<Partida> publicGames = partidaRepository.findAllPublicGamesInLobbyState();
    return publicGames.stream()
        .map(partidaMapper::toPublicGameDTO)
        .toList();
  }

  @Transactional
  public void unirseAPartidaPublica(String email, Long partidaId) {
    Partida partida = partidaRepository.findById(partidaId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    int jugadoresActuales = partida.getParticipaciones().size();

    unirseAPartida(partida, email);

    gameEventPublisher.playerJoined(partidaMapper.toPublicGameDTO(partida, jugadoresActuales + 1));
  }

  @Transactional
  public Partida unirseAPartidaPrivada(String email, String codigo) {
    Partida partida = partidaRepository.findByCodigo(codigo)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código de partida no válido"));

    unirseAPartida(partida, email);

    return partida;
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

    Jugador jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    ParticipacionId participacionId = new ParticipacionId(jugador.getId(), partida.getId());
    if (Boolean.FALSE.equals(participacionService.existsById(participacionId))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No estás en esta partida");
    }

    participacionService.deleteById(participacionId);
    participacionService.flush();

    long remaining = participacionService.countByPartidaId(partida.getId());

    if (remaining == 0) {
      partidaRepository.delete(partida);
      if (!Boolean.TRUE.equals(partida.getEsPrivada())) {
        gameEventPublisher.gameRemoved(partida.getId());
      }
    } else {
      if (Boolean.TRUE.equals(jugador.getId().equals(partida.getAnfitrion().getId()))) {
        Participacion newHost = participacionService.findFirstByPartidaId(partida.getId());
        if (newHost != null) {
          newHost.setEsAnfitrion(true);
          participacionService.save(newHost);
          partida.setAnfitrion(newHost.getJugador());
          partidaRepository.save(partida);
        }
      }

      if (!Boolean.TRUE.equals(partida.getEsPrivada())) {
        gameEventPublisher.playerLeft(partidaMapper.toPublicGameDTO(partida, (int) remaining));
      }
      gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
    }
  }

  @Transactional
  public void startGame(String email, Long gameId) {
    Partida partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getEstado() != EstadoPartida.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }

    Jugador jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    if (!jugador.getId().equals(partida.getAnfitrion().getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el anfitrión puede iniciar la partida");
    }

    List<Participacion> participaciones = participacionService.findAllByPartidaId(gameId);
    if (participaciones.size() < 3) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Se necesitan al menos 3 jugadores");
    }

    partida.setEstado(EstadoPartida.EN_CURSO);
    partida.setRondaActual(1);
    partida.setTurnoActual(0);
    partidaRepository.save(partida);

    List<JugadorEnPartida> jugadoresEnPartida = participaciones.stream()
        .map(p -> new JugadorEnPartida(p.getJugador().getId(), p.getJugador().getAlias(), 0))
        .toList();

    List<TipoCarta> tipoCartas = tipoCartaRepository.findAll();
    gameStateManager.crearJuego(gameId, jugadoresEnPartida, tipoCartas);

    if (!Boolean.TRUE.equals(partida.getEsPrivada())) {
      gameEventPublisher.gameRemoved(partida.getId());
    }
    gameEventPublisher.gameStarted(gameId);

    final int rondaInicial = 1;

    gameEventPublisher.roundPhase(gameId, rondaInicial, "SHUFFLING");

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, rondaInicial, "DEALT"),
        1,
        TimeUnit.SECONDS
    );

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, rondaInicial, "BIDS"),
        1500,
        TimeUnit.MILLISECONDS
    );
    
  }

  @Transactional(readOnly = true)
  public Long getActiveGameId(String email) {
    return partidaRepository.findActiveGameIdByEmail(email)
        .orElse(null);
  }

  @Transactional(readOnly = true)
  public TableStateDTO getTableState(String email, Long gameId) {
    Partida partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getEstado() != EstadoPartida.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }

    Jugador jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    EstadoJuego estadoJuego = gameStateManager.obtenerJuego(gameId);
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Integer miJugadorIndex = findJugadorIndex(estadoJuego, jugador.getId());
    Ronda rondaActual = estadoJuego.getRondaActual();

    if (rondaActual == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene ronda activa");
    }

    Mano miMano = rondaActual.getManos().stream()
        .filter(mano -> mano.getJugadorIndex().equals(miJugadorIndex))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    List<PlayerTableStateDTO> jugadores = buildPlayerTableStates(
        estadoJuego,
        rondaActual,
        miJugadorIndex
    );

    List<CardDTO> miManoDTO = miMano.getCartas().stream()
        .map(this::toCardDTO)
        .toList();

    return new TableStateDTO(
        gameId,
        estadoJuego.getNumeroRonda(),
        rondaActual.getFase() != null ? rondaActual.getFase().name() : null,
        rondaActual.getBazaActual() != null ? rondaActual.getBazaActual().getTurno() : null,
        rondaActual.getTurno(),
        rondaActual.getLider(),
        jugadores,
        miManoDTO
    );
  }

  private Integer findJugadorIndex(EstadoJuego estadoJuego, Integer jugadorId) {
    for (int i = 0; i < estadoJuego.getJugadores().size(); i++) {
      if (estadoJuego.getJugadores().get(i).jugadorId().equals(jugadorId)) {
        return i;
      }
    }

    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
  }

  private List<PlayerTableStateDTO> buildPlayerTableStates(EstadoJuego estadoJuego,
      Ronda rondaActual, Integer miJugadorIndex ) {

    List<PlayerTableStateDTO> jugadores = new ArrayList<>();

    List<JugadorEnPartida> jugadoresEnPartida = estadoJuego.getJugadores();

    for (int i = 0; i < jugadoresEnPartida.size(); i++) {

      JugadorEnPartida jugador = jugadoresEnPartida.get(i);
      Integer jugadorIndex = i;

      Mano mano = rondaActual.getManos().stream()
          .filter(m -> m.getJugadorIndex().equals(jugadorIndex))
          .findFirst()
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No se encontró la mano del jugador " + jugador.alias()
          ));

      Integer apuesta = rondaActual.getApuestas() != null
          ? rondaActual.getApuestas().get(jugadorIndex)
          : null;

      CardDTO cartaEnMesa = findCartaEnMesaDTO(
          rondaActual.getBazaActual(),
          jugadorIndex
      );

      jugadores.add(new PlayerTableStateDTO(
          jugador.jugadorId(),
          jugador.alias(),
          jugadorIndex,
          mano.getCartas() != null ? mano.getCartas().size() : 0,
          0,
          apuesta,
          jugadorIndex.equals(miJugadorIndex),
          jugadorIndex.equals(rondaActual.getTurno()),
          cartaEnMesa
      ));
    }

    return jugadores;
  }

  private CardDTO findCartaEnMesaDTO(Baza bazaActual, Integer jugadorIndex) {
    if (bazaActual == null || bazaActual.getJugadas() == null || bazaActual.getJugadas().isEmpty()) {
      return null;
    }

    return bazaActual.getJugadas().stream()
        .filter(jugada -> jugadorIndex.equals(jugada.getJugadorIndex()))
        .map(Jugada::getCartaJugada)
        .map(this::toCardDTO)
        .findFirst()
        .orElse(null);
  }

  private LobbyDTO buildLobbyDTO(Partida partida) {
    List<Participacion> participaciones = participacionService.findAllByPartidaId(partida.getId());
    return partidaMapper.toLobbyDTO(partida, participaciones);
  }

  private void crearParticipacion(Jugador jugador, Partida partida, Boolean esAnfitrion) {
    Participacion participacion = Participacion.builder()
        .id(new ParticipacionId(jugador.getId(), partida.getId()))
        .jugador(jugador)
        .partida(partida)
        .esAnfitrion(Boolean.TRUE.equals(esAnfitrion))
        .build();
    participacionService.save(participacion);
  }

  private String generarCodigo() {
    return UUID.randomUUID().toString().substring(0, 10).toUpperCase();
  }

  private void unirseAPartida(Partida partida, String email) {
    Jugador jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    errorAlUnirseAPartida(jugador, partida);

    crearParticipacion(jugador, partida, false);
    gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
  }

  private void errorAlUnirseAPartida(Jugador jugador, Partida partida) {
    int jugadoresActuales = partida.getParticipaciones().size();
    ParticipacionId participacionId = new ParticipacionId(jugador.getId(), partida.getId());

    if (partidaRepository.isJugadorInActiveGame(jugador.getEmail())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }
    if (partida.getEstado() != EstadoPartida.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }
    if (jugadoresActuales >= partida.getMaxJugadores()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida está llena");
    }
    if (Boolean.TRUE.equals(participacionService.existsById(participacionId))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en esta partida");
    }
  }

  @Transactional(readOnly = true)
  public HandDTO getMyHand(String email, Long gameId) {
    Partida partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getEstado() != EstadoPartida.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    Jugador jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    EstadoJuego estadoJuego = gameStateManager.obtenerJuego(gameId);
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Integer jugadorIndex = findJugadorIndex(estadoJuego, jugador.getId());

    final int jugadorIndexFinal = jugadorIndex;
    Mano miMano = estadoJuego.getRondaActual().getManos().stream()
      .filter(mano -> mano.getJugadorIndex().equals(jugadorIndexFinal))
      .findFirst()
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    List<CardDTO> cartas = miMano.getCartas().stream()
        .map(this::toCardDTO)
        .toList();

    return new HandDTO(
        gameId,
        estadoJuego.getNumeroRonda(),
        cartas
    );
  }

  private CardDTO toCardDTO(Carta carta) {
    return new CardDTO(
        carta.getId(),
        carta.getTipoCarta().getId(),
        carta.getTipoCarta().getCategoria() != null ? carta.getTipoCarta().getCategoria().name() : null,
        carta.getTipoCarta().getPalo() != null ? carta.getTipoCarta().getPalo().name() : null,
        carta.getTipoCarta().getNumero(),
        carta.getTipoCarta().getDescripcion()
    );
  }

  @Transactional
  public void nextRound(String email, Long gameId) {
    Partida partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    Jugador jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));
    List<Jugador> jugadores = partida.getParticipaciones().stream()
        .map(Participacion::getJugador)
        .toList();
    boolean perteneceALaPartida = jugadores.stream()
        .anyMatch(j -> j.getId().equals(jugador.getId()));

    if (partida.getEstado() != EstadoPartida.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    if (!perteneceALaPartida) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    if (!partida.getAnfitrion().getId().equals(jugador.getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el admin puede avanzar de ronda");
    }

    EstadoJuego estadoJuego = gameStateManager.avanzarRonda(gameId);
    Integer rondaActual = estadoJuego.getNumeroRonda();

    gameEventPublisher.roundPhase(gameId, rondaActual, "SHUFFLING");

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, rondaActual, "DEALT"),
        1,
        TimeUnit.SECONDS
    );

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, rondaActual, "APUESTAS"),
        1500,
        TimeUnit.MILLISECONDS
    );
  }

}
