package com.example.thief_king.service;

import com.example.thief_king.mapper.GameMapper;
import com.example.thief_king.model.dto.CreateGameDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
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
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.repository.*;
import com.example.thief_king.service.game.ScoreService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;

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
public class GameService {

  private static final String USUARIO_NO_ENCONTRADO = "Usuario no encontrado";
  private static final String PARTIDA_NO_ENCONTRADA = "Partida no encontrada";

  private final GameRepository gameRepository;
  private final PlayerService playerService;
  private final ParticipationService participacionService;
  private final GameEventPublisher gameEventPublisher;
  private final GameMapper partidaMapper;
  private final GameStateManager gameStateManager;
  private final CardTypeRepository tipoCartaRepository;
  private final ScheduledExecutorService roundEventsScheduler = Executors.newSingleThreadScheduledExecutor();
  private final GameRulesInterface gameRules;
  private final ScoreService scoreService;
  private final TableStateService tableStateService;
  private final GameStateMapper gameStateMapper;

  public GameService(GameRepository partidaRepository, PlayerService jugadorService,
      ParticipationService participacionService, GameEventPublisher gameEventPublisher,
      GameMapper partidaMapper, GameStateManager gameStateManager,
      CardTypeRepository tipoCartaRepository, GameRulesInterface gameRules, ScoreService scoreService,
      TableStateService tableStateService, GameStateMapper gameStateMapper) {
    this.gameRepository = partidaRepository;
    this.playerService = jugadorService;
    this.participacionService = participacionService;
    this.gameEventPublisher = gameEventPublisher;
    this.partidaMapper = partidaMapper;
    this.gameStateManager = gameStateManager;
    this.tipoCartaRepository = tipoCartaRepository;
    this.gameRules = gameRules;
    this.scoreService = scoreService;
    this.tableStateService = tableStateService;
    this.gameStateMapper = gameStateMapper;
  }

  public Game findById(Long id) {
    return gameRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
  }

  @Transactional
  public Long createGame(String email, CreateGameDTO dto) {
    if (gameRepository.isJugadorInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }

    Player host = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    Game game = Game.builder()
        .maxPlayers(dto.maxPlayers())
        .isPrivate(dto.isPrivate())
        .state(GameStateEnum.LOBBY)
        .creationDate(LocalDateTime.now())
        .code(Boolean.TRUE.equals(dto.isPrivate()) ? generarCodigo() : null)
        .host(host)
        .scoringMethod(dto.scoringMethod() != null ? dto.scoringMethod() : ScoringMethod.CLASSIC)
        .build();

    game = gameRepository.save(game);

    crearParticipacion(host, game, true);

    if (!Boolean.TRUE.equals(dto.isPrivate())) {
      gameEventPublisher.created(partidaMapper.toPublicGameDTO(game, 1));
    }
    return game.getId();
  }

  @Transactional(readOnly = true)
  public List<PublicGameDTO> findAllPublicGamesInLobbyState() {
    List<Game> publicGames = gameRepository.findAllPublicGamesInLobbyState();
    return publicGames.stream()
        .map(partidaMapper::toPublicGameDTO)
        .toList();
  }

  @Transactional
  public void unirseAPartidaPublica(String email, Long partidaId) {
    Game partida = gameRepository.findById(partidaId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    int jugadoresActuales = partida.getParticipations().size();

    unirseAPartida(partida, email);

    gameEventPublisher.playerJoined(partidaMapper.toPublicGameDTO(partida, jugadoresActuales + 1));
  }

  @Transactional
  public Game unirseAPartidaPrivada(String email, String codigo) {
    Game partida = gameRepository.findByCodigo(codigo)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código de partida no válido"));

    unirseAPartida(partida, email);

    return partida;
  }

  @Transactional(readOnly = true)
  public LobbyDTO getLobbyData(Long gameId) {
    Game partida = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    return buildLobbyDTO(partida);
  }

  @Transactional
  public void abandonarPartida(String email, Long gameId) {
    Game partida = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    Player jugador = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    ParticipationId participacionId = new ParticipationId(jugador.getId(), partida.getId());
    if (Boolean.FALSE.equals(participacionService.existsById(participacionId))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No estás en esta partida");
    }

    participacionService.deleteById(participacionId);
    participacionService.flush();

    long remaining = participacionService.countByPartidaId(partida.getId());

    if (remaining == 0) {
      gameRepository.delete(partida);
      if (!Boolean.TRUE.equals(partida.getIsPrivate())) {
        gameEventPublisher.gameRemoved(partida.getId());
      }
    } else {
      if (Boolean.TRUE.equals(jugador.getId().equals(partida.getHost().getId()))) {
        Participation newHost = participacionService.findFirstByPartidaId(partida.getId());
        if (newHost != null) {
          newHost.setIsHost(true);
          participacionService.save(newHost);
          partida.setHost(newHost.getPlayer());
          gameRepository.save(partida);
        }
      }

      if (!Boolean.TRUE.equals(partida.getIsPrivate())) {
        gameEventPublisher.playerLeft(partidaMapper.toPublicGameDTO(partida, (int) remaining));
      }
      gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
    }
  }

  @Transactional
  public void startGame(String email, Long gameId) {
    Game partida = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getState() != GameStateEnum.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }

    Player jugador = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    if (!jugador.getId().equals(partida.getHost().getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el anfitrión puede iniciar la partida");
    }

    List<Participation> participaciones = participacionService.findAllByPartidaId(gameId);
    if (participaciones.size() < 3) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Se necesitan al menos 3 jugadores");
    }

    partida.setState(GameStateEnum.IN_PROGRESS);
    partida.setCurrentRound(1);
    partida.setCurrentTurn(0);
    gameRepository.save(partida);

    List<PlayerOnGame> jugadoresEnPartida = participaciones.stream()
        .map(p -> new PlayerOnGame(p.getPlayer().getId(), p.getPlayer().getAlias(), 0))
        .toList();

    List<CardType> tipoCartas = tipoCartaRepository.findAll();
    gameStateManager.crearJuego(gameId, jugadoresEnPartida, tipoCartas);

    if (!Boolean.TRUE.equals(partida.getIsPrivate())) {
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
        () -> gameEventPublisher.roundPhase(gameId, rondaInicial, "BETS"),
        1500,
        TimeUnit.MILLISECONDS
    );
    
  }

  @Transactional(readOnly = true)
  public Long getActiveGameId(String email) {
    return gameRepository.findActiveGameIdByEmail(email)
        .orElse(null);
  }

  @Transactional(readOnly = true)
  public TableStateDTO getTableState(String email, Long gameId) {
    Game partida = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getState() != GameStateEnum.IN_PROGRESS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }

    Player jugador = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    GameState estadoJuego = gameStateManager.getGame(gameId);
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Round rondaActual = estadoJuego.getCurrentRound();
    if (rondaActual == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene ronda activa");
    }

    // Delegate player table states to TableStateService (includes card visibility)
    List<PlayerTableStateDTO> jugadores = tableStateService.buildPlayerTableStates(partida, jugador);

    // Get my hand via TableStateService to apply visibility policy
    List<CardDTO> miManoDTO = getMyHandWithVisibility(partida, jugador);

    // Winning play
    Play winningPlay = tableStateService.findWinningPlay(rondaActual.getCurrentTrick());
    Integer winningPlayerIndex = winningPlay != null ? winningPlay.getPlayerIndex() : null;
    CardDTO actualWinningCardDTO = winningPlay != null
        ? gameStateMapper.toCardDTO(winningPlay.getPlayedCard())
        : null;

    // Winning player alias
    String winningPlayerAlias = winningPlayerIndex != null
        ? estadoJuego.getPlayers().get(winningPlayerIndex).alias()
        : null;

    // Round results
    List<RoundScoreDTO> roundResults = scoreService.calculateAllPlayersRoundPoints(estadoJuego, partida, rondaActual);

    return new TableStateDTO(
        gameId,
        estadoJuego.getRoundNumber(),
        rondaActual.getRoundPhase() != null ? rondaActual.getRoundPhase().name() : null,
        rondaActual.getCurrentTrick() != null ? rondaActual.getCurrentTrick().getTurn() : null,
        rondaActual.getTurn(),
        rondaActual.getLeader(),
        jugadores,
        miManoDTO,
        actualWinningCardDTO,
        winningPlayerAlias,
        winningPlayerIndex,
        roundResults
    );
  }

  private List<CardDTO> getMyHandWithVisibility(Game partida, Player jugador) {
    GameState estadoJuego = gameStateManager.getGame(partida.getId());
    Round rondaActual = estadoJuego.getCurrentRound();

    Integer myPlayerIndex = findPlayerIndex(estadoJuego, jugador.getId());

    Hand miMano = rondaActual.getHands().stream()
        .filter(mano -> mano.getPlayerIndex().equals(myPlayerIndex))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    // Return player's cards directly without visibility transformation
    return gameStateMapper.toCardDTOList(miMano.getCards());
  }

  public Integer findPlayerIndex(GameState estadoJuego, Integer jugadorId) {
    for (int i = 0; i < estadoJuego.getPlayers().size(); i++) {
      if (estadoJuego.getPlayers().get(i).playerId().equals(jugadorId)) {
        return i;
      }
    }

    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida");
  }

  private LobbyDTO buildLobbyDTO(Game partida) {
    List<Participation> participaciones = participacionService.findAllByPartidaId(partida.getId());
    return partidaMapper.toLobbyDTO(partida, participaciones);
  }

  private void crearParticipacion(Player jugador, Game partida, Boolean esAnfitrion) {
    Participation participacion = Participation.builder()
        .id(new ParticipationId(jugador.getId(), partida.getId()))
        .player(jugador)
        .game(partida)
        .isHost(Boolean.TRUE.equals(esAnfitrion))
        .build();
    participacionService.save(participacion);
  }

  private String generarCodigo() {
    return UUID.randomUUID().toString().substring(0, 10).toUpperCase();
  }

  private void unirseAPartida(Game partida, String email) {
    Player jugador = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    errorAlUnirseAPartida(jugador, partida);

    crearParticipacion(jugador, partida, false);
    gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
  }

  private void errorAlUnirseAPartida(Player jugador, Game partida) {
    int jugadoresActuales = partida.getParticipations().size();
    ParticipationId participacionId = new ParticipationId(jugador.getId(), partida.getId());

    if (gameRepository.isJugadorInActiveGame(jugador.getEmail())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }
    if (partida.getState() != GameStateEnum.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }
    if (jugadoresActuales >= partida.getMaxPlayers()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida está llena");
    }
    if (Boolean.TRUE.equals(participacionService.existsById(participacionId))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en esta partida");
    }
  }

  @Transactional(readOnly = true)
  public HandDTO getMyHand(String email, Long gameId) {
    Game partida = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getState() != GameStateEnum.IN_PROGRESS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    Player jugador = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    GameState estadoJuego = gameStateManager.getGame(gameId);
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Integer jugadorIndex = findPlayerIndex(estadoJuego, jugador.getId());
    Round rondaActual = estadoJuego.getCurrentRound();

    Hand miMano = rondaActual.getHands().stream()
        .filter(mano -> mano.getPlayerIndex().equals(jugadorIndex))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    // Return player's cards directly without visibility transformation
    List<CardDTO> cartas = gameStateMapper.toCardDTOList(miMano.getCards());

    return new HandDTO(
        gameId,
        estadoJuego.getRoundNumber(),
        cartas
    );
  }

  @Transactional
  public void nextRound(String email, Long gameId) {
    Game partida = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    Player jugador = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));
    List<Player> jugadores = partida.getParticipations().stream()
        .map(Participation::getPlayer)
        .toList();
    boolean perteneceALaPartida = jugadores.stream()
        .anyMatch(j -> j.getId().equals(jugador.getId()));

    if (partida.getState() != GameStateEnum.IN_PROGRESS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    if (!perteneceALaPartida) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    if (!partida.getHost().getId().equals(jugador.getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el admin puede avanzar de ronda");
    }

    GameState estadoJuego = gameStateManager.avanzarRonda(gameId);
    Integer rondaActual = estadoJuego.getRoundNumber();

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
