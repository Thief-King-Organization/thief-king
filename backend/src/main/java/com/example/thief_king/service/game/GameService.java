package com.example.thief_king.service.game;

import com.example.thief_king.mapper.PartidaMapper;
import com.example.thief_king.model.dto.CrearPartidaDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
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
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.repository.*;
import com.example.thief_king.service.game.round.RoundService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class GameService {

  private static final String USUARIO_NO_ENCONTRADO = "Usuario no encontrado";
  private static final String PARTIDA_NO_ENCONTRADA = "Partida no encontrada";

  private final GameRepository partidaRepository;
  private final PlayerService jugadorService;
  private final ParticipacionService participacionService;
  private final GameEventPublisher gameEventPublisher;
  private final PartidaMapper partidaMapper;
  private final GameStateManager gameStateManager;
  private final TipoCartaRepository tipoCartaRepository;
  private final ScheduledExecutorService roundEventsScheduler = Executors.newSingleThreadScheduledExecutor();
  private final GameRulesInterface gameRules;
  private final RoundService roundService;
  private final PlayerService playerService;

  public GameService(GameRepository partidaRepository, PlayerService jugadorService,
      ParticipacionService participacionService, GameEventPublisher gameEventPublisher,
      PartidaMapper partidaMapper, GameStateManager gameStateManager,
      TipoCartaRepository tipoCartaRepository, GameRulesInterface gameRules,
      RoundService roundService, PlayerService playerService) {
    this.partidaRepository = partidaRepository;
    this.jugadorService = jugadorService;
    this.participacionService = participacionService;
    this.gameEventPublisher = gameEventPublisher;
    this.partidaMapper = partidaMapper;
    this.gameStateManager = gameStateManager;
    this.tipoCartaRepository = tipoCartaRepository;
    this.gameRules = gameRules;
    this.roundService = roundService;
    this.playerService = playerService;
  }

  public Game findById(Long id) {
    return partidaRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
  }

  public void save(Game game) {
    partidaRepository.save(game);
  }

  @Transactional
  public Long crearPartida(String email, CrearPartidaDTO dto) {
    if (partidaRepository.isJugadorInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }

    Player anfitrion = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    Game partida = Game.builder()
        .maxJugadores(dto.maxJugadores())
        .esPrivada(dto.esPrivada())
        .estado(GameStateEnum.LOBBY)
        .fechaCreacion(LocalDateTime.now())
        .codigo(Boolean.TRUE.equals(dto.esPrivada()) ? generarCodigo() : null)
        .anfitrion(anfitrion)
        .scoringMethod(dto.scoringMethod() != null ? dto.scoringMethod() : ScoringMethod.CLASSIC)
        .build();

    this.save(partida);

    crearParticipacion(anfitrion, partida, true);

    if (!Boolean.TRUE.equals(dto.esPrivada())) {
      gameEventPublisher.created(partidaMapper.toPublicGameDTO(partida, 1));
    }
    return partida.getId();
  }

  @Transactional(readOnly = true)
  public List<PublicGameDTO> findAllPublicGamesInLobbyState() {
    List<Game> publicGames = partidaRepository.findAllPublicGamesInLobbyState();
    return publicGames.stream()
        .map(partidaMapper::toPublicGameDTO)
        .toList();
  }

  @Transactional
  public void unirseAPartidaPublica(String email, Long partidaId) {
    Game partida = partidaRepository.findById(partidaId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    int jugadoresActuales = partida.getParticipations().size();

    unirseAPartida(partida, email);

    gameEventPublisher.playerJoined(partidaMapper.toPublicGameDTO(partida, jugadoresActuales + 1));
  }

  @Transactional
  public Game unirseAPartidaPrivada(String email, String codigo) {
    Game partida = partidaRepository.findByCodigo(codigo)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código de partida no válido"));

    unirseAPartida(partida, email);

    return partida;
  }

  @Transactional(readOnly = true)
  public LobbyDTO getLobbyData(String email, Long gameId) {
    if (!participacionService.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    Game partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
    return buildLobbyDTO(partida);
  }

  @Transactional
  public void leaveLobby(String email, Long gameId) {
    Game partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    Player jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    ParticipationId participacionId = new ParticipationId(jugador.getId(), partida.getId());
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
        Participation newHost = participacionService.findFirstByPartidaId(partida.getId());
        if (newHost != null) {
          newHost.setIsHost(true);
          participacionService.save(newHost);
          partida.setAnfitrion(newHost.getPlayer());
          this.save(partida);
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
    Game partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getEstado() != GameStateEnum.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }

    Player jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    if (!jugador.getId().equals(partida.getAnfitrion().getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el anfitrión puede iniciar la partida");
    }

    List<Participation> participaciones = participacionService.findAllByPartidaId(gameId);
    if (participaciones.size() < 3) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Se necesitan al menos 3 jugadores");
    }

    partida.setEstado(GameStateEnum.EN_CURSO);
    partida.setRondaActual(1);
    partida.setTurnoActual(0);
    this.save(partida);

    List<PlayerOnGame> jugadoresEnPartida = participaciones.stream()
        .map(p -> new PlayerOnGame(p.getPlayer().getId(), p.getPlayer().getAlias(), 0))
        .toList();

    List<CardType> tipoCartas = tipoCartaRepository.findAll();
    gameStateManager.createGame(gameId, jugadoresEnPartida, tipoCartas);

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
        () -> {
          GameState gameState = gameStateManager.getGameState(gameId);
          Round currentRound = gameState.getCurrentRound();

          currentRound.setRoundPhase(RoundPhase.APUESTAS);
          currentRound.setTurn(currentRound.getLeader());

          partida.setTurnoActual(currentRound.getLeader());
          this.save(partida);

          gameEventPublisher.roundPhase(gameId, rondaInicial, "BETS");
          gameEventPublisher.publishTableStateChanged(gameId);
        },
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
    if (!participacionService.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    Game partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getEstado() != GameStateEnum.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }

    Player jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    GameState estadoJuego = gameStateManager.getGameState(gameId);
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Integer miJugadorIndex = playerService.findPlayerIndex(estadoJuego, jugador.getId());
    Round rondaActual = estadoJuego.getCurrentRound();

    if (rondaActual == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene ronda activa");
    }

    
    Hand miMano = rondaActual.getHands().stream()
        .filter(mano -> mano.getPlayerIndex().equals(miJugadorIndex))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    List<PlayerTableStateDTO> jugadores = buildPlayerTableStates(estadoJuego, rondaActual, miJugadorIndex);

    // TODO TEST ONLY: forzar Gata Ladrona en la mano del jugador que consulta el estado
    if (miJugadorIndex == 0 && miMano.getCards() != null && !miMano.getCards().isEmpty()) {
      CardType gataLadronaType = tipoCartaRepository.findById("VERDE_1")
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No existe el tipo de carta GATA_LADRONA"
          ));

      miMano.getCards().set(
          0,
          Card.builder()
              .id(-999)
              .cardType(gataLadronaType)
              .build()
      );
    }

    // TODO TEST ONLY: forzar Gata Ladrona en la mano del jugador que consulta el estado
    if (miJugadorIndex == 1 && miMano.getCards() != null && !miMano.getCards().isEmpty()) {
      CardType gataLadronaType = tipoCartaRepository.findById("POLICIA")
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No existe el tipo de carta GATA_LADRONA"
          ));

      miMano.getCards().set(
          0,
          Card.builder()
              .id(-999)
              .cardType(gataLadronaType)
              .build()
      );
    }

    // TODO TEST ONLY: forzar Gata Ladrona en la mano del jugador que consulta el estado
    if (miJugadorIndex == 2 && miMano.getCards() != null && !miMano.getCards().isEmpty()) {
      CardType gataLadronaType = tipoCartaRepository.findById("GUANTE_BLANCO")
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No existe el tipo de carta GATA_LADRONA"
          ));

      miMano.getCards().set(
          0,
          Card.builder()
              .id(-999)
              .cardType(gataLadronaType)
              .build()
      );
    }
    List<CardDTO> miManoDTO = miMano.getCards().stream().map(this::toCardDTO).toList();

    Play winningPlay = findWinningPlay(rondaActual.getCurrentTrick());

    Integer winningPlayerIndex = winningPlay != null ? winningPlay.getPlayerIndex() : null;

    CardDTO actualWinningCardDTO = winningPlay != null ? toCardDTO(winningPlay.getPlayedCard()) : null;

    String winningPlayerAlias = findAliasByPlayerIndex(estadoJuego, winningPlayerIndex);

    Play lastPlay = getLastPlay(rondaActual.getCurrentTrick());

    Integer lastPlayedPlayerIndex = lastPlay != null ? lastPlay.getPlayerIndex() : null;

    CardDTO lastPlayedCardDTO = lastPlay != null ? toCardDTO(lastPlay.getPlayedCard()) : null;

    String lastPlayedPlayerAlias = findAliasByPlayerIndex(estadoJuego, lastPlayedPlayerIndex);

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
        lastPlayedCardDTO,
        lastPlayedPlayerAlias,
        lastPlayedPlayerIndex
    );
  }

  private Play getLastPlay(Trick currentTrick) {
    if (currentTrick == null || currentTrick.getPlays().isEmpty() || currentTrick.getPlays() == null) {
      return null;
    }

    return currentTrick.getPlays().stream().max(Comparator.comparing(Play::getOrder)).orElse(null);
  }

  private Play findWinningPlay(Trick currentTrick) {
    if (
        currentTrick == null ||
        currentTrick.getPlays() == null ||
        currentTrick.getPlays().isEmpty()
    ) {
      return null;
    }

    return gameRules.determineTrickWinner(currentTrick);
  }

  private String findAliasByPlayerIndex(GameState estadoJuego, Integer playerIndex) {
    if (
        playerIndex == null ||
        estadoJuego == null ||
        estadoJuego.getPlayers() == null ||
        playerIndex < 0 ||
        playerIndex >= estadoJuego.getPlayers().size()
    ) {
      return null;
    }

    return estadoJuego.getPlayers().get(playerIndex).alias();
  }

  private List<PlayerTableStateDTO> buildPlayerTableStates(GameState estadoJuego,
      Round rondaActual, Integer miJugadorIndex ) {

    List<PlayerTableStateDTO> jugadores = new ArrayList<>();

    List<PlayerOnGame> jugadoresEnPartida = estadoJuego.getPlayers();

    for (int i = 0; i < jugadoresEnPartida.size(); i++) {

      PlayerOnGame jugador = jugadoresEnPartida.get(i);
      Integer jugadorIndex = i;
      boolean isInactive = estadoJuego.getInactivePlayerIds().contains(i);

      if (isInactive) {
        jugadores.add(new PlayerTableStateDTO(
            jugador.jugadorId(),
            jugador.alias(),
            jugadorIndex,
            0,
            null,
            null,
            jugadorIndex.equals(miJugadorIndex),
            false,
            null,
            true
        ));
        continue;
      }

      Hand mano = rondaActual.getHands().stream()
          .filter(m -> m.getPlayerIndex().equals(jugadorIndex))
          .findFirst()
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No se encontró la mano del jugador " + jugador.alias()
          ));

      Integer apuesta = rondaActual.getBets() != null
          ? rondaActual.getBets().get(jugadorIndex)
          : null;

      CardDTO cartaEnMesa = findCartaEnMesaDTO(
          rondaActual.getCurrentTrick(),
          jugadorIndex
      );
      Integer wonTricks = null;

      if (jugadorIndex.equals(miJugadorIndex)) {
        wonTricks = rondaActual.getWonTricks() != null
            ? rondaActual.getWonTricks().getOrDefault(jugadorIndex, 0)
            : 0;
      }
      jugadores.add(new PlayerTableStateDTO(
          jugador.jugadorId(),
          jugador.alias(),
          jugadorIndex,
          mano.getCards() != null ? mano.getCards().size() : 0,
          wonTricks,
          apuesta,
          jugadorIndex.equals(miJugadorIndex),
          jugadorIndex.equals(rondaActual.getTurn()),
          cartaEnMesa,
          false
      ));
    }

    return jugadores;
  }

  private CardDTO findCartaEnMesaDTO(Trick bazaActual, Integer jugadorIndex) {
    if (bazaActual == null || bazaActual.getPlays() == null || bazaActual.getPlays().isEmpty()) {
      return null;
    }

    return bazaActual.getPlays().stream()
        .filter(jugada -> jugadorIndex.equals(jugada.getPlayerIndex()))
        .map(Play::getPlayedCard)
        .map(this::toCardDTO)
        .findFirst()
        .orElse(null);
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
    Player jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    errorAlUnirseAPartida(jugador, partida);

    crearParticipacion(jugador, partida, false);
    gameEventPublisher.lobbyUpdated(partida.getId(), buildLobbyDTO(partida));
  }

  private void errorAlUnirseAPartida(Player jugador, Game partida) {
    int jugadoresActuales = partida.getParticipations().size();
    ParticipationId participacionId = new ParticipationId(jugador.getId(), partida.getId());

    if (partidaRepository.isJugadorInActiveGame(jugador.getEmail())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }
    if (partida.getEstado() != GameStateEnum.LOBBY) {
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
    if (!participacionService.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    Game partida = partidaRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));

    if (partida.getEstado() != GameStateEnum.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    Player jugador = jugadorService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));

    GameState estadoJuego = gameStateManager.getGameState(gameId);
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Integer jugadorIndex = playerService.findPlayerIndex(estadoJuego, jugador.getId());

    final int jugadorIndexFinal = jugadorIndex;
    Hand miMano = estadoJuego.getCurrentRound().getHands().stream()
      .filter(mano -> mano.getPlayerIndex().equals(jugadorIndexFinal))
      .findFirst()
      .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    List<CardDTO> cartas = miMano.getCards().stream()
        .map(this::toCardDTO)
        .toList();

    return new HandDTO(
        gameId,
        estadoJuego.getRoundNumber(),
        cartas
    );
  }

  private CardDTO toCardDTO(Card carta) {
    return new CardDTO(
        carta.getId(),
        carta.getCardType().getId(),
        carta.getCardType().getCategory() != null ? carta.getCardType().getCategory().name() : null,
        carta.getCardType().getSuit() != null ? carta.getCardType().getSuit().name() : null,
        carta.getCardType().getNumber(),
        carta.getCardType().getDescription()
    );
  }

  public void nextRound(Long gameId) {
    roundService.advanceToNextRound(gameId);
  }
}
