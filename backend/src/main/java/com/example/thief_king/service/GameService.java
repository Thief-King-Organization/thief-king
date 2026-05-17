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
import com.example.thief_king.model.enums.RoundPhase;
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

  private static final String USER_NOT_FOUND = "Usuario no encontrado";
  private static final String GAME_NOT_FOUND = "Partida no encontrada";

  private final GameRepository gameRepository;
  private final PlayerService playerService;
  private final ParticipationService participationService;
  private final GameEventPublisher gameEventPublisher;
  private final GameMapper gameMapper;
  private final GameStateManager gameStateManager;
  private final CardTypeRepository cardTypeRepository;
  private final ScheduledExecutorService roundEventsScheduler = Executors.newSingleThreadScheduledExecutor();
  private final GameRulesInterface gameRules;
  private final ScoreService scoreService;
  private final TableStateService tableStateService;
  private final GameStateMapper gameStateMapper;

  public GameService(GameRepository gameRepository, PlayerService playerService,
      ParticipationService participationService, GameEventPublisher gameEventPublisher,
      GameMapper gameMapper, GameStateManager gameStateManager,
      CardTypeRepository cardTypeRepository, GameRulesInterface gameRules, ScoreService scoreService,
      TableStateService tableStateService, GameStateMapper gameStateMapper) {
    this.gameRepository = gameRepository;
    this.playerService = playerService;
    this.participationService = participationService;
    this.gameEventPublisher = gameEventPublisher;
    this.gameMapper = gameMapper;
    this.gameStateManager = gameStateManager;
    this.cardTypeRepository = cardTypeRepository;
    this.gameRules = gameRules;
    this.scoreService = scoreService;
    this.tableStateService = tableStateService;
    this.gameStateMapper = gameStateMapper;
  }

  public Game findById(Long id) {
    return gameRepository.findById(id)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));
  }

  @Transactional
  public Long createGame(String email, CreateGameDTO dto) {
    if (gameRepository.isPlayerInActiveGame(email)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }

    Player host = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));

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

    createParticipation(host, game, true);

    if (!Boolean.TRUE.equals(dto.isPrivate())) {
      gameEventPublisher.created(gameMapper.toPublicGameDTO(game, 1));
    }
    return game.getId();
  }

  @Transactional(readOnly = true)
  public List<PublicGameDTO> findAllPublicGamesInLobbyState() {
    List<Game> publicGames = gameRepository.findAllPublicGamesInLobbyState();
    return publicGames.stream()
        .map(gameMapper::toPublicGameDTO)
        .toList();
  }

  @Transactional
  public void joinPublicGame(String email, Long partidaId) {
    Game game = gameRepository.findById(partidaId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));
    int currentPlayers = game.getParticipations().size();

    joinGame(game, email);

    gameEventPublisher.playerJoined(gameMapper.toPublicGameDTO(game, currentPlayers + 1));
  }

  @Transactional
  public Game joinPrivateGame(String email, String codigo) {
    Game game = gameRepository.findByCode(codigo)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código de partida no válido"));

    joinGame(game, email);

    return game;
  }

  @Transactional(readOnly = true)
  public LobbyDTO getLobbyData(Long gameId) {
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));
    return buildLobbyDTO(game);
  }

  @Transactional
  public void leaveGame(String email, Long gameId) {
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));

    Player player = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));

    ParticipationId participationId = new ParticipationId(player.getId(), game.getId());
    if (Boolean.FALSE.equals(participationService.existsById(participationId))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No estás en esta partida");
    }

    participationService.deleteById(participationId);
    participationService.flush();

    long remaining = participationService.countByGameId(game.getId());

    if (remaining == 0) {
      gameRepository.delete(game);
      if (!Boolean.TRUE.equals(game.getIsPrivate())) {
        gameEventPublisher.gameRemoved(game.getId());
      }
    } else {
      if (Boolean.TRUE.equals(player.getId().equals(game.getHost().getId()))) {
        Participation newHost = participationService.findFirstByGameId(game.getId());
        if (newHost != null) {
          newHost.setIsHost(true);
          participationService.save(newHost);
          game.setHost(newHost.getPlayer());
          gameRepository.save(game);
        }
      }

      if (!Boolean.TRUE.equals(game.getIsPrivate())) {
        gameEventPublisher.playerLeft(gameMapper.toPublicGameDTO(game, (int) remaining));
      }
      gameEventPublisher.lobbyUpdated(game.getId(), buildLobbyDTO(game));
    }
  }

  @Transactional
  public void startGame(String email, Long gameId) {
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));

    if (game.getState() != GameStateEnum.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }

    Player player = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));

    if (!player.getId().equals(game.getHost().getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el anfitrión puede iniciar la partida");
    }

    List<Participation> participations = participationService.findAllByGameId(gameId);
    if (participations.size() < 3) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Se necesitan al menos 3 jugadores");
    }

    game.setState(GameStateEnum.IN_PROGRESS);
    game.setCurrentRound(1);
    game.setCurrentTurn(0);
    gameRepository.save(game);

    List<PlayerOnGame> playersInGame = participations.stream()
        .map(p -> new PlayerOnGame(p.getPlayer().getId(), p.getPlayer().getAlias(), 0))
        .toList();

    List<CardType> cardTypes = cardTypeRepository.findAll();
    gameStateManager.createGame(gameId, playersInGame, cardTypes);

    if (!Boolean.TRUE.equals(game.getIsPrivate())) {
      gameEventPublisher.gameRemoved(game.getId());
    }
    gameEventPublisher.gameStarted(gameId);

    final int initialRound = 1;

    gameEventPublisher.roundPhase(gameId, initialRound, "SHUFFLING");

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, initialRound, "DEALT"),
        1,
        TimeUnit.SECONDS
    );

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, initialRound, "BETS"),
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
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));

    if (game.getState() != GameStateEnum.IN_PROGRESS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }

    Player player = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));

    GameState gameState = gameStateManager.getGame(gameId);
    if (gameState == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Round currentRound = gameState.getCurrentRound();
    if (currentRound == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene ronda activa");
    }

    // Delegate player table states to TableStateService (includes card visibility)
    List<PlayerTableStateDTO> players = tableStateService.buildPlayerTableStates(game, player);

    // Get my hand via TableStateService to apply visibility policy
    List<CardDTO> myHandDTO = getMyHandWithVisibility(game, player);

    // Winning play
    Play winningPlay = tableStateService.findWinningPlay(currentRound.getCurrentTrick());
    Integer winningPlayerIndex = winningPlay != null ? winningPlay.getPlayerIndex() : null;
    CardDTO actualWinningCardDTO = winningPlay != null
        ? gameStateMapper.toCardDTO(winningPlay.getPlayedCard())
        : null;

    // Winning player alias
    String winningPlayerAlias = winningPlayerIndex != null
        ? gameState.getPlayers().get(winningPlayerIndex).alias()
        : null;

    // Round results
    List<RoundScoreDTO> roundResults = scoreService.calculateAllPlayersRoundPoints(gameState, game, currentRound);

    return new TableStateDTO(
        gameId,
        gameState.getRoundNumber(),
        currentRound.getRoundPhase() != null ? currentRound.getRoundPhase().name() : null,
        currentRound.getCurrentTrick() != null ? currentRound.getCurrentTrick().getTurn() : null,
        currentRound.getTurn(),
        currentRound.getLeader(),
        players,
        myHandDTO,
        actualWinningCardDTO,
        winningPlayerAlias,
        winningPlayerIndex,
        roundResults
    );
  }

  private List<CardDTO> getMyHandWithVisibility(Game game, Player player) {
    GameState gameState = gameStateManager.getGame(game.getId());
    Round currentRound = gameState.getCurrentRound();

    Integer myPlayerIndex = findPlayerIndex(gameState, player.getId());

    Hand myHand = currentRound.getHands().stream()
        .filter(hand -> hand.getPlayerIndex().equals(myPlayerIndex))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    // Return player's cards directly without visibility transformation
    return gameStateMapper.toCardDTOList(myHand.getCards());
  }

  public Integer findPlayerIndex(GameState gameState, Integer playerId) {
    for (int i = 0; i < gameState.getPlayers().size(); i++) {
      if (gameState.getPlayers().get(i).playerId().equals(playerId)) {
        return i;
      }
    }

    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida");
  }

  private LobbyDTO buildLobbyDTO(Game game) {
    List<Participation> participations = participationService.findAllByGameId(game.getId());
    return gameMapper.toLobbyDTO(game, participations);
  }

  private void createParticipation(Player player, Game game, Boolean isHost) {
    Participation participation = Participation.builder()
        .id(new ParticipationId(player.getId(), game.getId()))
        .player(player)
        .game(game)
        .isHost(Boolean.TRUE.equals(isHost))
        .build();
    participationService.save(participation);
  }

  private String generarCodigo() {
    return UUID.randomUUID().toString().substring(0, 10).toUpperCase();
  }

  private void joinGame(Game game, String email) {
    Player player = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));

    validateJoinGame(player, game);

    createParticipation(player, game, false);
    gameEventPublisher.lobbyUpdated(game.getId(), buildLobbyDTO(game));
  }

  private void validateJoinGame(Player player, Game game) {
    int currentPlayers = game.getParticipations().size();
    ParticipationId participationId = new ParticipationId(player.getId(), game.getId());

    if (gameRepository.isPlayerInActiveGame(player.getEmail())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en una partida activa");
    }
    if (game.getState() != GameStateEnum.LOBBY) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en fase de espera");
    }
    if (currentPlayers >= game.getMaxPlayers()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida está llena");
    }
    if (Boolean.TRUE.equals(participationService.existsById(participationId))) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya estás en esta partida");
    }
  }

  @Transactional(readOnly = true)
  public HandDTO getMyHand(String email, Long gameId) {
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));

    if (game.getState() != GameStateEnum.IN_PROGRESS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    Player player = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));

    GameState gameState = gameStateManager.getGame(gameId);
    if (gameState == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Integer playerIndex = findPlayerIndex(gameState, player.getId());
    Round currentRound = gameState.getCurrentRound();

    Hand myHand = currentRound.getHands().stream()
        .filter(hand -> hand.getPlayerIndex().equals(playerIndex))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No se encontró la mano del jugador"));

    // Return player's cards directly without visibility transformation
    List<CardDTO> cards = gameStateMapper.toCardDTOList(myHand.getCards());

    return new HandDTO(
        gameId,
        gameState.getRoundNumber(),
        cards
    );
  }

  @Transactional
  public void nextRound(String email, Long gameId) {
    Game game = gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, GAME_NOT_FOUND));
    Player player = playerService.getPlayerByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USER_NOT_FOUND));
    List<Player> players = game.getParticipations().stream()
        .map(Participation::getPlayer)
        .toList();
    boolean isPartOfGame = players.stream()
        .anyMatch(j -> j.getId().equals(player.getId()));

    if (game.getState() != GameStateEnum.IN_PROGRESS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
    if (!isPartOfGame) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    if (!game.getHost().getId().equals(player.getId())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Solo el admin puede avanzar de ronda");
    }

    GameState gameState = gameStateManager.advanceRound(gameId);
    Integer currentRound = gameState.getRoundNumber();

    gameEventPublisher.roundPhase(gameId, currentRound, "SHUFFLING");

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, currentRound, "DEALT"),
        1,
        TimeUnit.SECONDS
    );

    roundEventsScheduler.schedule(
        () -> gameEventPublisher.roundPhase(gameId, currentRound, RoundPhase.BETS.name()),
        1500,
        TimeUnit.MILLISECONDS
    );
  }

}
