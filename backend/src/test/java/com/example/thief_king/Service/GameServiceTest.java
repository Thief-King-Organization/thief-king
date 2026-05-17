package com.example.thief_king.service;

import com.example.thief_king.mapper.GameMapper;
import com.example.thief_king.model.dto.CreateGameDTO;
import com.example.thief_king.model.dto.LobbyDTO;
import com.example.thief_king.model.dto.PublicGameDTO;
import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.HandDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.dto.game.TableStateDTO;
import com.example.thief_king.model.entity.rol.Player;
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
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.repository.CardTypeRepository;
import com.example.thief_king.service.game.ScoreService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;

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
class GameServiceTest {

  @Mock
  private GameRepository gameRepository;

  @Mock
  private PlayerService playerService;

  @Mock
  private ParticipationService participationService;

  @Mock
  private GameEventPublisher publicGamesEvents;

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private CardTypeRepository cardTypeRepository;

  @Mock
  private GameRulesInterface gameRules;

  @Mock
  private ScoreService scoreService;

  @Mock
  private TableStateService tableStateService;

  @Spy
  private GameStateMapper gameStateMapper;

  @Spy
  private GameMapper gameMapper;

  @InjectMocks
  private GameService gameService;

  private static final String PLAYER_EMAIL = "player@test.com";
  private static final String HOST_EMAIL = "host@test.com";
  private static final Long PARTIDA_ID = 100L;
  private static final String VALID_CODE_10 = "ABCDEFGHIJ";

  @Test
  void createPublicGameCorrectly() {
    // GIVEN
    CreateGameDTO dto = new CreateGameDTO(4, false);
    Player host = createHost();
    String email = host.getEmail();
    Long expectedGameId = PARTIDA_ID;

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(host));

    when(gameRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(expectedGameId);
      return p;
    });

    // WHEN
    Long gameId = gameService.createGame(email, dto);

    // THEN
    assertNotNull(gameId);
    assertEquals(expectedGameId, gameId);

    ArgumentCaptor<Game> gameCaptor = ArgumentCaptor.forClass(Game.class);
    verify(gameRepository).save(gameCaptor.capture());
    Game savedPartida = gameCaptor.getValue();

    assertEquals(4, savedPartida.getMaxPlayers());
    assertFalse(savedPartida.getIsPrivate());
    assertNull(savedPartida.getCode());
    assertEquals(GameStateEnum.LOBBY, savedPartida.getState());

    ArgumentCaptor<Participation> participacionCaptor = ArgumentCaptor.forClass(Participation.class);
    verify(participationService).save(participacionCaptor.capture());
    Participation savedParticipacion = participacionCaptor.getValue();

    assertEquals(host, savedParticipacion.getPlayer());
    assertEquals(expectedGameId, savedParticipacion.getGame().getId());
    assertTrue(savedParticipacion.getIsHost());
  }

  @Test
  void createPrivateGameGeneratesCode() {
    // GIVEN

    CreateGameDTO dto = new CreateGameDTO(2, true);
    Player anfitrion = createHost();
    String email = anfitrion.getEmail();
    Long gameId = PARTIDA_ID;

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(anfitrion));
    when(gameRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(gameId);
      return p;
    });

    // WHEN
    gameService.createGame(email, dto);

    // THEN
    ArgumentCaptor<Game> captor = ArgumentCaptor.forClass(Game.class);
    verify(gameRepository).save(captor.capture());
    Game savedPartida = captor.getValue();

    assertTrue(savedPartida.getIsPrivate());
    assertNotNull(savedPartida.getCode());
    assertEquals(10, savedPartida.getCode().length());
  }

  @Test
  void createPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";
    CreateGameDTO dto = new CreateGameDTO(4, false);

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(true);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.createGame(email, dto));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Ya estás en una partida activa", ex.getReason());

    verify(gameRepository, never()).save(any());
  }

  @Test
  void createPartidaFailsIfUserNotFound() {
    // GIVEN
    String email = "ghost@test.com";
    CreateGameDTO dto = new CreateGameDTO(4, false);

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.createGame(email, dto));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
  }

  @Test
  void createPartidaPublicaEmiteEventoCreated() {
    // GIVEN
    Long expectedPartidaId = PARTIDA_ID;
    CreateGameDTO dto = new CreateGameDTO(4, false);
    Player anfitrion = createHost();
    String email = anfitrion.getEmail();

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(gameRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participationService).save(any(Participation.class));

    // WHEN
    Long partidaId = gameService.createGame(email, dto);

    // THEN
    assertEquals(expectedPartidaId, partidaId);

    ArgumentCaptor<PublicGameDTO> payloadCaptor = ArgumentCaptor.forClass(PublicGameDTO.class);
    verify(publicGamesEvents, times(1)).created(payloadCaptor.capture());

    PublicGameDTO payload = payloadCaptor.getValue();
    assertEquals(expectedPartidaId, payload.id());
    assertEquals(4, payload.maxPlayers());
    assertEquals(1, payload.currentPlayers());
  }

  @Test
  void createPartidaPrivadaNoEmiteEventoCreated() {
    // GIVEN
    Long expectedPartidaId = PARTIDA_ID;
    CreateGameDTO dto = new CreateGameDTO(2, true);

    Player anfitrion = createHost();
    String email = anfitrion.getEmail();

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(anfitrion));

    when(gameRepository.save(any(Game.class))).thenAnswer(i -> {
      Game p = i.getArgument(0);
      p.setId(expectedPartidaId);
      return p;
    });

    doAnswer(i -> i.getArgument(0)).when(participationService).save(any(Participation.class));

    // WHEN
    Long partidaId = gameService.createGame(email, dto);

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
    when(gameRepository.findById(s.partida().getId())).thenReturn(Optional.of(s.partida()));

    gameService.unirseAPartidaPublica(s.email(), s.partida().getId());

    ArgumentCaptor<Participation> captor = ArgumentCaptor.forClass(Participation.class);
    verify(participationService).save(captor.capture());
    Participation saved = captor.getValue();

    assertEquals(s.jugador(), saved.getPlayer());
    assertEquals(s.partida(), saved.getGame());
    assertFalse(saved.getIsHost());

    verify(publicGamesEvents).playerJoined(any(PublicGameDTO.class));
  }

  @Test
  void joinPartidaPrivadaCorrectly() {
    String validCode = VALID_CODE_10;
    JoinSetup s = prepareJoinSetup(true);
    when(gameRepository.findByCodigo(validCode)).thenReturn(Optional.of(s.partida()));

    gameService.unirseAPartidaPrivada(s.email(), validCode);

    ArgumentCaptor<Participation> captor = ArgumentCaptor.forClass(Participation.class);
    verify(participationService).save(captor.capture());
  }

  @Test
  void joinPartidaFailsIfPlayerBusy() {
    // GIVEN
    String email = "busy@test.com";

    Player jugador = createPlayer(email, 2);
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long partidaId = partida.getId();
    partida.setParticipations(java.util.List.of());

    when(gameRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(jugador));
    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(true);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.unirseAPartidaPublica(email, partidaId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Ya estás en una partida activa", ex.getReason());
    verify(participationService, never()).save(any());
  }

  @Test
  void joinPartidaFailsIfGameFull() {
    // GIVEN
    String email = PLAYER_EMAIL;

    Player jugador = createPlayer(email, 2);

    Player anfitrion = createHost();

    Game partida = createGame(anfitrion, 2, false, GameStateEnum.LOBBY);
    Long partidaId = partida.getId();

    Participation p1 = Participation.builder().id(new ParticipationId(1, partidaId)).build();
    Participation p2 = Participation.builder().id(new ParticipationId(3, partidaId)).build();
    partida.setParticipations(java.util.List.of(p1, p2));

    when(gameRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(jugador));
    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.unirseAPartidaPublica(email, partidaId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida está llena", ex.getReason());
    verify(participationService, never()).save(any());
  }

  @Test
  void joinPartidaFailsIfGameNotInLobby() {
    // GIVEN
    String email = PLAYER_EMAIL;

    Player jugador = createPlayer(email, 2);
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.IN_PROGRESS);
    Long partidaId = partida.getId();
    partida.setParticipations(java.util.List.of());

    when(gameRepository.findById(partidaId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(jugador));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.unirseAPartidaPublica(email, partidaId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());
    verify(participationService, never()).save(any());
  }

  // ──────────────────────────────────────────────────
  // TESTS: abandonarPartida
  // ──────────────────────────────────────────────────

  @Test
  void abandonarPartidaFailsIfGameNotFound() {
    // GIVEN
    String email = PLAYER_EMAIL;
    Long gameId = 999L;

    when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.abandonarPartida(email, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());
    verify(participationService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaFailsIfPlayerNotFound() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);

    when(gameRepository.findById(partida.getId())).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(PLAYER_EMAIL)).thenReturn(Optional.empty());

    Long gameId = partida.getId();

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.abandonarPartida(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());
    verify(participationService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaFailsIfPlayerNotInGame() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Player jugador = createPlayer(PLAYER_EMAIL, 2);

    when(gameRepository.findById(partida.getId())).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(false);

    Long gameId = partida.getId();

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.abandonarPartida(PLAYER_EMAIL, gameId));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("No estás en esta partida", ex.getReason());
    verify(participationService, never()).deleteById(any());
  }

  @Test
  void abandonarPartidaLastPlayerDeletesPublicGame() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participationService.countByPartidaId(gameId)).thenReturn(0L);

    // WHEN
    gameService.abandonarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(participationService).deleteById(any(ParticipationId.class));
    verify(participationService).flush();
    verify(gameRepository).delete(partida);
    verify(publicGamesEvents).gameRemoved(gameId);
    verify(publicGamesEvents, never()).playerLeft(any());
    verify(publicGamesEvents, never()).lobbyUpdated(anyLong(), any());
  }

  @Test
  void abandonarPartidaLastPlayerDeletesPrivateGameNoEvent() {
    // GIVEN
    Player anfitrion = createHost();
    Game partida = createGame(anfitrion, 4, true, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participationService.countByPartidaId(gameId)).thenReturn(0L);

    // WHEN
    gameService.abandonarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(gameRepository).delete(partida);
    verify(publicGamesEvents, never()).gameRemoved(anyLong());
    verify(publicGamesEvents, never()).playerLeft(any());
  }

  @Test
  void abandonarPartidaNonHostPublicEmitsPlayerLeft() {
    // GIVEN
    Player anfitrion = createHost();
    Player jugador = createPlayer(PLAYER_EMAIL, 2);
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participationService.countByPartidaId(gameId)).thenReturn(1L);
    when(participationService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of());

    // WHEN
    gameService.abandonarPartida(PLAYER_EMAIL, gameId);

    // THEN
    verify(participationService).deleteById(any(ParticipationId.class));
    verify(gameRepository, never()).delete(any());

    verify(publicGamesEvents).playerLeft(any(PublicGameDTO.class));
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  @Test
  void abandonarPartidaNonHostPrivateNoPlayerLeftEvent() {
    // GIVEN
    Player anfitrion = createHost();
    Player jugador = createPlayer(PLAYER_EMAIL, 2);
    Game partida = createGame(anfitrion, 4, true, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(jugador));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participationService.countByPartidaId(gameId)).thenReturn(1L);
    when(participationService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of());

    // WHEN
    gameService.abandonarPartida(PLAYER_EMAIL, gameId);

    // THEN
    verify(participationService).deleteById(any(ParticipationId.class));
    verify(gameRepository, never()).delete(any());

    verify(publicGamesEvents, never()).playerLeft(any());
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  @Test
  void abandonarPartidaHostLeavesReassignsHost() {
    // GIVEN
    Player anfitrion = createHost();
    Player jugador2 = createPlayer(PLAYER_EMAIL, 2);
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    Participation newHostParticipacion = createParticipation(jugador2, partida, false);

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(anfitrion));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(true);
    when(participationService.countByPartidaId(gameId)).thenReturn(1L);
    when(participationService.findFirstByPartidaId(gameId)).thenReturn(newHostParticipacion);
    when(participationService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of(newHostParticipacion));

    // WHEN
    gameService.abandonarPartida(HOST_EMAIL, gameId);

    // THEN
    verify(participationService).deleteById(any(ParticipationId.class));

    assertTrue(newHostParticipacion.getIsHost());
    verify(participationService).save(newHostParticipacion);

    assertEquals(jugador2, partida.getHost());
    verify(gameRepository).save(partida);

    verify(publicGamesEvents).playerLeft(any(PublicGameDTO.class));
    verify(publicGamesEvents).lobbyUpdated(eq(gameId), any(LobbyDTO.class));
  }

  // ──────────────────────────────────────────────────
  // TESTS: findAllPublicGames
  // ──────────────────────────────────────────────────

  @Test
  void findAllPublicGamesReturnsListCorrectly() {
    // GIVEN
    Player anfitrion1 = createHost();
    anfitrion1.setAlias("host1");
    Player anfitrion2 = createPlayer("other@test.com", 3);
    anfitrion2.setAlias("host2");

    Game partida1 = createGame(anfitrion1, 4, false, GameStateEnum.LOBBY);
    partida1.setId(1L);
    partida1.setParticipations(java.util.List.of(
        createParticipation(anfitrion1, partida1, true)));

    Game partida2 = createGame(anfitrion2, 6, false, GameStateEnum.LOBBY);
    partida2.setId(2L);
    partida2.setParticipations(java.util.List.of(
        createParticipation(anfitrion2, partida2, true)));

    when(gameRepository.findAllPublicGamesInLobbyState()).thenReturn(java.util.List.of(partida1, partida2));

    // WHEN
    java.util.List<PublicGameDTO> result = gameService.findAllPublicGamesInLobbyState();

    // THEN
    assertEquals(2, result.size());
    verify(gameRepository).findAllPublicGamesInLobbyState();
  }

  @Test
  void findAllPublicGamesReturnsEmptyList() {
    // GIVEN
    when(gameRepository.findAllPublicGamesInLobbyState()).thenReturn(java.util.List.of());

    // WHEN
    java.util.List<PublicGameDTO> result = gameService.findAllPublicGamesInLobbyState();

    // THEN
    assertTrue(result.isEmpty());
    verify(gameRepository).findAllPublicGamesInLobbyState();
  }

  @Test
  void findAllPublicGamesMapsFieldsCorrectly() {
    // GIVEN
    Player anfitrion = createHost();
    anfitrion.setAlias("kingThief");

    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    partida.setId(42L);

    Participation p1 = createParticipation(anfitrion, partida, true);
    Player jugador2 = createPlayer(PLAYER_EMAIL, 2);
    Participation p2 = createParticipation(jugador2, partida, false);
    partida.setParticipations(java.util.List.of(p1, p2));

    when(gameRepository.findAllPublicGamesInLobbyState()).thenReturn(java.util.List.of(partida));

    // WHEN
    java.util.List<PublicGameDTO> result = gameService.findAllPublicGamesInLobbyState();

    // THEN
    assertEquals(1, result.size());
    PublicGameDTO dto = result.get(0);
    assertEquals(42L, dto.id());
    assertEquals(4, dto.maxPlayers());
    assertEquals(2, dto.currentPlayers());
    assertEquals("kingThief", dto.host());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getLobbyData
  // ──────────────────────────────────────────────────

  @Test
  void getLobbyDataReturnsCorrectly() {
    // GIVEN
    Player anfitrion = createHost();
    anfitrion.setAlias("lobbyHost");
    Game partida = createGame(anfitrion, 4, false, GameStateEnum.LOBBY);
    Long gameId = partida.getId();

    Participation participacion = createParticipation(anfitrion, partida, true);

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(partida));
    when(participationService.findAllByPartidaId(gameId)).thenReturn(java.util.List.of(participacion));

    // WHEN
    LobbyDTO result = gameService.getLobbyData(gameId);

    // THEN
    assertNotNull(result);
    assertEquals(gameId, result.id());
    assertEquals(4, result.maxPlayers());
    assertFalse(result.isPrivate());
    assertEquals("lobbyHost", result.host());
    assertEquals(1, result.players().size());
    assertTrue(result.players().get(0).isHost());
  }

  @Test
  void getLobbyDataFailsIfGameNotFound() {
    // GIVEN
    Long gameId = 999L;
    when(gameRepository.findById(gameId)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getLobbyData(gameId));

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

    when(gameRepository.findActiveGameIdByEmail(email)).thenReturn(Optional.of(expectedId));

    // WHEN
    Long result = gameService.getActiveGameId(email);

    // THEN
    assertEquals(expectedId, result);
    verify(gameRepository).findActiveGameIdByEmail(email);
  }

  @Test
  void getActiveGameIdReturnsNullWhenNoActiveGame() {
    // GIVEN
    String email = PLAYER_EMAIL;

    when(gameRepository.findActiveGameIdByEmail(email)).thenReturn(Optional.empty());

    // WHEN
    Long result = gameService.getActiveGameId(email);

    // THEN
    assertNull(result);
    verify(gameRepository).findActiveGameIdByEmail(email);
  }

    // ──────────────────────────────────────────────────
  // TESTS: startGame / iniciarPartida
  // ──────────────────────────────────────────────────

  @Test
  void startGameFailsIfGameNotFound() {
    // GIVEN
    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());

    verify(gameRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
    verify(publicGamesEvents, never()).gameStarted(anyLong());
  }

  @Test
  void startGameFailsIfGameIsNotInLobbyState() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en fase de espera", ex.getReason());

    verify(playerService, never()).getPlayerByEmail(anyString());
    verify(gameRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfUserNotFound() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(gameRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfRequesterIsNotHost() {
    // GIVEN
    Player host = createHost();
    Player player = createPlayer(PLAYER_EMAIL, 2);
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(PLAYER_EMAIL)).thenReturn(Optional.of(player));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(PLAYER_EMAIL, game.getId()));

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("Solo el anfitrión puede iniciar la partida", ex.getReason());

    verify(participationService, never()).findAllByPartidaId(anyLong());
    verify(gameRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
  }

  @Test
  void startGameFailsIfThereAreLessThanThreePlayers() {
    // GIVEN
    Player host = createHost();
    Player player = createPlayer(PLAYER_EMAIL, 2);
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    Participation p1 = createParticipation(host, game, true);
    Participation p2 = createParticipation(player, game, false);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participationService.findAllByPartidaId(game.getId())).thenReturn(List.of(p1, p2));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.startGame(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("Se necesitan al menos 3 jugadores", ex.getReason());

    verify(gameRepository, never()).save(any());
    verify(gameStateManager, never()).crearJuego(anyLong(), any(), any());
    verify(publicGamesEvents, never()).gameStarted(anyLong());
  }

  @Test
  void startPublicGameSuccessfully() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Player player3 = createPlayer("player3@test.com", 3);
    player3.setAlias("player3");

    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);
    Long gameId = game.getId();

    Participation p1 = createParticipation(host, game, true);
    Participation p2 = createParticipation(player2, game, false);
    Participation p3 = createParticipation(player3, game, false);

    List<Participation> participations = List.of(p1, p2, p3);
    List<CardType> cardTypes = List.of(mock(CardType.class), mock(CardType.class));

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participationService.findAllByPartidaId(gameId)).thenReturn(participations);
    when(cardTypeRepository.findAll()).thenReturn(cardTypes);
    when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // WHEN
    gameService.startGame(HOST_EMAIL, gameId);

    // THEN
    assertEquals(GameStateEnum.IN_PROGRESS, game.getState());
    assertEquals(1, game.getCurrentRound());
    assertEquals(0, game.getCurrentTurn());

    verify(gameRepository).save(game);

    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<PlayerOnGame>> playersCaptor = ArgumentCaptor.forClass(List.class);
    @SuppressWarnings("unchecked")
    ArgumentCaptor<List<CardType>> cardTypesCaptor = ArgumentCaptor.forClass(List.class);

    verify(gameStateManager).crearJuego(eq(gameId), playersCaptor.capture(), cardTypesCaptor.capture());

    List<PlayerOnGame> playersInGame = playersCaptor.getValue();
    assertEquals(3, playersInGame.size());

    assertEquals(host.getId(), playersInGame.get(0).playerId());
    assertEquals("host", playersInGame.get(0).alias());

    assertEquals(player2.getId(), playersInGame.get(1).playerId());
    assertEquals("player2", playersInGame.get(1).alias());

    assertEquals(player3.getId(), playersInGame.get(2).playerId());
    assertEquals("player3", playersInGame.get(2).alias());

    assertEquals(cardTypes, cardTypesCaptor.getValue());

    verify(publicGamesEvents).gameRemoved(gameId);
    verify(publicGamesEvents).gameStarted(gameId);
    verify(publicGamesEvents).roundPhase(gameId, 1, "SHUFFLING");
  }

  @Test
  void startPrivateGameSuccessfullyDoesNotEmitGameRemoved() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Player player3 = createPlayer("player3@test.com", 3);
    player3.setAlias("player3");

    Game game = createGame(host, 4, true, GameStateEnum.LOBBY);
    Long gameId = game.getId();

    Participation p1 = createParticipation(host, game, true);
    Participation p2 = createParticipation(player2, game, false);
    Participation p3 = createParticipation(player3, game, false);

    List<CardType> cardTypes = List.of(mock(CardType.class));

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(participationService.findAllByPartidaId(gameId)).thenReturn(List.of(p1, p2, p3));
    when(cardTypeRepository.findAll()).thenReturn(cardTypes);
    when(gameRepository.save(any(Game.class))).thenAnswer(invocation -> invocation.getArgument(0));

    // WHEN
    gameService.startGame(HOST_EMAIL, gameId);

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
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    CardType goldSevenType = createCardType("gold-7", CardCategory.NUMERO, Suit.AMARILLO, 7, "Gold seven");
    CardType thiefType = createCardType("thief", CardCategory.LADRON, Suit.NEGRO, null, "Thief");

    Card card1 = createCard(101, goldSevenType);
    Card card2 = createCard(102, thiefType);

    GameState gameState = createGameStateForHand(host, gameId, List.of(card1, card2));

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    // WHEN
    HandDTO result = gameService.getMyHand(HOST_EMAIL, gameId);

    // THEN
    assertNotNull(result);
    assertEquals(gameId, result.gameId());
    assertEquals(2, result.round());
    assertEquals(2, result.cards().size());

    assertEquals(101, result.cards().get(0).id());
    assertEquals("gold-7", result.cards().get(0).typeId());
    assertEquals("NUMERO", result.cards().get(0).category());
    assertEquals("AMARILLO", result.cards().get(0).suit());
    assertEquals(7, result.cards().get(0).number());
    assertEquals("Gold seven", result.cards().get(0).description());

    assertEquals(102, result.cards().get(1).id());
    assertEquals("thief", result.cards().get(1).typeId());
    assertEquals("LADRON", result.cards().get(1).category());
    assertEquals("NEGRO", result.cards().get(1).suit());
    assertNull(result.cards().get(1).number());
    assertEquals("Thief", result.cards().get(1).description());
  }

  @Test
  void getMyHandFailsIfGameNotFound() {
    // GIVEN
    when(gameRepository.findById(PARTIDA_ID)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getMyHand(HOST_EMAIL, PARTIDA_ID));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Partida no encontrada", ex.getReason());

    verify(playerService, never()).getPlayerByEmail(anyString());
    verify(gameStateManager, never()).getGame(anyLong());
  }

  @Test
  void getMyHandFailsIfGameIsNotInProgress() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.LOBBY);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
    assertEquals("La partida no está en curso", ex.getReason());

    verify(playerService, never()).getPlayerByEmail(anyString());
    verify(gameStateManager, never()).getGame(anyLong());
  }

  @Test
  void getMyHandFailsIfUserNotFound() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.empty());

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("Usuario no encontrado", ex.getReason());

    verify(gameStateManager, never()).getGame(anyLong());
  }

  @Test
  void getMyHandFailsIfGameStateCannotBeLoaded() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(game.getId())).thenReturn(null);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getMyHand(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    assertEquals("Error al obtener el estado del juego", ex.getReason());
  }

  @Test
  void getMyHandFailsIfPlayerDoesNotBelongToGame() {
    // GIVEN
    Player requester = createPlayer(HOST_EMAIL, 99);
    requester.setAlias("outsider");

    Player realPlayer = createPlayer("real@test.com", 1);
    realPlayer.setAlias("real");

    Game game = createGame(realPlayer, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(realPlayer.getId(), realPlayer.getAlias(), 0)))
        .currentRound(Round.builder()
            .roundNumber(1)
            .roundPhase(RoundPhase.DEAL)
            .hands(List.of())
            .build())
        .build();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(requester));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getMyHand(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("El jugador no pertenece a esta partida", ex.getReason());
  }

  @Test
  void getMyHandFailsIfPlayerHandIsMissing() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(3)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(Round.builder()
            .roundNumber(3)
            .roundPhase(RoundPhase.GAME)
            .hands(List.of(
                Hand.builder()
                    .playerIndex(1)
                    .cards(List.of())
                    .build()))
            .build())
        .build();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getMyHand(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("No se encontró la mano del jugador", ex.getReason());
  }

  // ──────────────────────────────────────────────────
  // TESTS: getTableState
  // ──────────────────────────────────────────────────

  @Test
  void getTableStateReturnsMyHandAndPlayerSummariesCorrectly() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    CardType myType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");
    CardType tableType = createCardType("purple-9", CardCategory.NUMERO, Suit.MORADO, 9, "Purple nine");

    Card myCard1 = createCard(201, myType);
    Card myCard2 = createCard(202, myType);
    Card playedCard = createCard(301, tableType);

    Hand myHand = Hand.builder()
        .playerIndex(0)
        .cards(List.of(myCard1, myCard2))
        .build();

    Hand otherHand = Hand.builder()
        .playerIndex(1)
        .cards(List.of(createCard(401, myType)))
        .build();

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(List.of(
            Play.builder()
                .order(1)
                .playerIndex(1)
                .playedCard(playedCard)
                .build()))
        .build();

    Round currentRound = Round.builder()
        .roundNumber(2)
        .roundPhase(RoundPhase.GAME)
        .leader(0)
        .turn(1)
        .bets(Map.of(0, 1, 1, 0))
        .currentTrick(trick)
        .hands(List.of(myHand, otherHand))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(2)
        .players(List.of(
            new PlayerOnGame(host.getId(), host.getAlias(), 0),
            new PlayerOnGame(player2.getId(), player2.getAlias(), 0)))
        .currentRound(currentRound)
        .build();

    when(tableStateService.findWinningPlay(trick)).thenReturn(trick.getPlays().get(0));
    when(tableStateService.buildPlayerTableStates(eq(game), eq(host)))
        .thenReturn(List.of(
            new PlayerTableStateDTO(host.getId(), "host", 0, 2, 0, 1, true, false, null),
            new PlayerTableStateDTO(player2.getId(), "player2", 1, 1, 0, 0, false, true,
                new CardDTO(301, "purple-9", "NUMERO", "MORADO", 9, "Purple nine"))
        ));

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    // WHEN
    TableStateDTO result = gameService.getTableState(HOST_EMAIL, gameId);

    // THEN
    assertNotNull(result);
    assertEquals(gameId, result.gameId());
    assertEquals(2, result.round());
    assertEquals("GAME", result.roundPhase());
    assertEquals(1, result.currentTrick());
    assertEquals(1, result.playerTurnIndex());
    assertEquals(0, result.playerLeaderIndex());

    assertEquals(2, result.myHand().size());
    assertEquals(201, result.myHand().get(0).id());
    assertEquals(202, result.myHand().get(1).id());

    assertNotNull(result.winningCard());
    assertEquals(301, result.winningCard().id());
    assertEquals(1, result.winningPlayerIndex());
    assertEquals("player2", result.winningPlayerAlias());

    assertEquals(2, result.players().size());

    PlayerTableStateDTO me = result.players().get(0);
    assertEquals(host.getId(), me.playerId());
    assertEquals("host", me.alias());
    assertEquals(0, me.playerIndex());
    assertEquals(2, me.cardsLeft());
    assertEquals(1, me.bet());
    assertTrue(me.isMe());
    assertFalse(me.isTurn());
    assertNull(me.cardOnTable());

    PlayerTableStateDTO other = result.players().get(1);
    assertEquals(player2.getId(), other.playerId());
    assertEquals("player2", other.alias());
    assertEquals(1, other.playerIndex());
    assertEquals(1, other.cardsLeft());
    assertEquals(0, other.bet());
    assertFalse(other.isMe());
    assertTrue(other.isTurn());
    assertNotNull(other.cardOnTable());
    assertEquals(301, other.cardOnTable().id());
    assertEquals("purple-9", other.cardOnTable().typeId());
  }

  @Test
  void getTableStateFailsIfPlayerHandIsMissing() {
    // GIVEN
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(Round.builder()
            .roundNumber(1)
            .roundPhase(RoundPhase.DEAL)
            .hands(List.of(
                Hand.builder()
                    .playerIndex(3)
                    .cards(List.of())
                    .build()))
            .build())
        .build();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getTableState(HOST_EMAIL, gameId));

    assertEquals(HttpStatus.NOT_FOUND, ex.getStatusCode());
    assertEquals("No se encontró la mano del jugador", ex.getReason());
  }

  @Test
  void getTableStateFailsIfGameStateIsNull() {
    // GIVEN
    Player host = createHost();
    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);

    when(gameRepository.findById(game.getId())).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(game.getId())).thenReturn(null);

    // WHEN & THEN
    ResponseStatusException ex = assertThrows(ResponseStatusException.class,
        () -> gameService.getTableState(HOST_EMAIL, game.getId()));

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
    assertEquals("Error al obtener el estado del juego", ex.getReason());
  }

  // Tests de carta ganadora C1.10
  @Test
  void getTableStateReturnsNullWinningCardWhenNoCurrentTrick() {
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    CardType cardType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.GAME)
        .leader(0)
        .turn(0)
        .bets(Map.of(0, 0))
        .currentTrick(null)
        .hands(List.of(
            Hand.builder()
                .playerIndex(0)
                .cards(List.of(createCard(101, cardType)))
                .build()
        ))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(currentRound)
        .build();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    TableStateDTO result = gameService.getTableState(HOST_EMAIL, gameId);

    assertNull(result.winningCard());
    assertNull(result.winningPlayerIndex());
    assertNull(result.winningPlayerAlias());

    verify(gameRules, never()).determineTrickWinner(any());
  }

  @Test
  void getTableStateReturnsNullWinningCardWhenCurrentTrickHasNoPlays() {
    Player host = createHost();
    host.setAlias("host");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    CardType cardType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(List.of())
        .build();

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.GAME)
        .leader(0)
        .turn(0)
        .bets(Map.of(0, 0))
        .currentTrick(trick)
        .hands(List.of(
            Hand.builder()
                .playerIndex(0)
                .cards(List.of(createCard(101, cardType)))
                .build()
        ))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(new PlayerOnGame(host.getId(), host.getAlias(), 0)))
        .currentRound(currentRound)
        .build();

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    TableStateDTO result = gameService.getTableState(HOST_EMAIL, gameId);

    assertNull(result.winningCard());
    assertNull(result.winningPlayerIndex());
    assertNull(result.winningPlayerAlias());

    verify(gameRules, never()).determineTrickWinner(any());
  }

  @Test
  void getTableStateReturnsCurrentWinningCardWhenTrickHasPlays() {
    Player host = createHost();
    host.setAlias("host");

    Player player2 = createPlayer("player2@test.com", 2);
    player2.setAlias("player2");

    Game game = createGame(host, 4, false, GameStateEnum.IN_PROGRESS);
    Long gameId = game.getId();

    CardType greenFiveType = createCardType("green-5", CardCategory.NUMERO, Suit.VERDE, 5, "Green five");
    CardType blackTwoType = createCardType("black-2", CardCategory.NUMERO, Suit.NEGRO, 2, "Black two");

    Card hostCard = createCard(101, greenFiveType);
    Card winningCard = createCard(202, blackTwoType);

    Play hostPlay = Play.builder()
        .order(0)
        .playerIndex(0)
        .playedCard(hostCard)
        .build();

    Play winningPlay = Play.builder()
        .order(1)
        .playerIndex(1)
        .playedCard(winningCard)
        .build();

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(List.of(hostPlay, winningPlay))
        .build();

    Round currentRound = Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.GAME)
        .leader(0)
        .turn(1)
        .bets(Map.of(0, 0, 1, 1))
        .currentTrick(trick)
        .hands(List.of(
            Hand.builder()
                .playerIndex(0)
                .cards(List.of(createCard(301, greenFiveType)))
                .build(),
            Hand.builder()
                .playerIndex(1)
                .cards(List.of(createCard(302, greenFiveType)))
                .build()
        ))
        .build();

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .roundNumber(1)
        .players(List.of(
            new PlayerOnGame(host.getId(), host.getAlias(), 0),
            new PlayerOnGame(player2.getId(), player2.getAlias(), 0)
        ))
        .currentRound(currentRound)
        .build();

    when(tableStateService.findWinningPlay(trick)).thenReturn(winningPlay);

    when(gameRepository.findById(gameId)).thenReturn(Optional.of(game));
    when(playerService.getPlayerByEmail(HOST_EMAIL)).thenReturn(Optional.of(host));
    when(gameStateManager.getGame(gameId)).thenReturn(gameState);

    TableStateDTO result = gameService.getTableState(HOST_EMAIL, gameId);

    assertNotNull(result.winningCard());
    assertEquals(202, result.winningCard().id());
    assertEquals("black-2", result.winningCard().typeId());
    assertEquals("NUMERO", result.winningCard().category());
    assertEquals("NEGRO", result.winningCard().suit());
    assertEquals(2, result.winningCard().number());

    assertEquals(1, result.winningPlayerIndex());
    assertEquals("player2", result.winningPlayerAlias());

    verify(tableStateService).findWinningPlay(trick);
  }

  // End tests carta ganadora C1.10

  private CardType createCardType(String id, CardCategory category, Suit suit, Integer number, String description) {
    return CardType.builder()
        .id(id)
        .category(category)
        .suit(suit)
        .number(number)
        .description(description)
        .build();
  }

  private Card createCard(Integer id, CardType cardType) {
    return Card.builder()
        .id(id)
        .cardType(cardType)
        .build();
  }

  private GameState createGameStateForHand(Player player, Long gameId, List<Card> cards) {
    Hand hand = Hand.builder()
        .playerIndex(0)
        .cards(cards)
        .build();

    Round round = Round.builder()
        .roundNumber(2)
        .roundPhase(RoundPhase.DEAL)
        .leader(0)
        .turn(0)
        .hands(List.of(hand))
        .build();

    return GameState.builder()
        .gameId(gameId)
        .roundNumber(2)
        .players(List.of(new PlayerOnGame(player.getId(), player.getAlias(), 0)))
        .currentRound(round)
        .build();
  }

  private Player createHost() {
    Player anfitrion = new Player();
    anfitrion.setId(1);
    anfitrion.setEmail(HOST_EMAIL);
    return anfitrion;
  }

  private Player createPlayer(String email, int id) {
    Player jugador = new Player();
    jugador.setId(id);
    jugador.setEmail(email);
    return jugador;
  }

  private Participation createParticipation(Player jugador, Game partida, boolean esAnfitrion) {
    Participation participacion = Participation.builder()
        .player(jugador)
        .game(partida)
        .isHost(esAnfitrion)
        .build();
    participacion.setId(new ParticipationId(jugador.getId(), partida.getId()));
    return participacion;
  }

  private Game createGame(Player anfitrion, Integer maxJugadores, boolean esPrivada, GameStateEnum lobby) {
    Long partidaId = PARTIDA_ID;
    Game partida = Game.builder()
        .maxPlayers(maxJugadores)
        .isPrivate(esPrivada)
        .state(lobby)
        .host(anfitrion)
        .build();
    partida.setId(partidaId);
    return partida;
  }

  private record JoinSetup(String email, Player jugador, Player anfitrion, Game partida, Participation existente) {
  }

  private JoinSetup prepareJoinSetup(boolean privada) {
    String email = PLAYER_EMAIL;
    Player jugador = createPlayer(email, 2);
    Player anfitrion = createHost();

    Game partida = createGame(anfitrion, 4, privada, GameStateEnum.LOBBY);
    Long partidaId = partida.getId();

    Participation existente = createParticipation(anfitrion, partida, true);
    partida.setParticipations(java.util.List.of(existente));

    when(gameRepository.isJugadorInActiveGame(email)).thenReturn(false);
    when(playerService.getPlayerByEmail(email)).thenReturn(Optional.of(jugador));
    when(participationService.existsById(any(ParticipationId.class))).thenReturn(false);
    doAnswer(i -> i.getArgument(0)).when(participationService).save(any(Participation.class));
    when(participationService.findAllByPartidaId(partidaId)).thenReturn(java.util.List.of(existente));

    return new JoinSetup(email, jugador, anfitrion, partida, existente);
  }
}
