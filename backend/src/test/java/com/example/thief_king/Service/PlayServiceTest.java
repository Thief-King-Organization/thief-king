package com.example.thief_king.service;

import com.example.thief_king.model.entity.partida.*;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.GameStateValidator;
import com.example.thief_king.service.game.card.CardService;
import com.example.thief_king.service.game.play.PlayService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.services.ClassicThiefKingRulesService;
import com.example.thief_king.service.game.trick.TrickService;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;

@ExtendWith(MockitoExtension.class)
class PlayServiceTest {

  @Mock private GameService gameService;
  @Mock private PlayerService playerService;
  @Mock private GameStateManager gameStateManager;
  @Mock private GameEventPublisher gameEventPublisher;
  @Mock private GameStateValidator gameStateValidator;
  @Mock private GameRepository partidaRepository;
  @Mock private com.example.thief_king.service.game.score.ScoreService scoreService;
  @Mock private ClassicThiefKingRulesService classicRules;
  @Mock private TrickService trickService;
  @Mock private CardService cardService;
  @Mock private ParticipacionService participacionService;

  private PlayService playService;
  private Map<String, GameRulesInterface> strategies;
  private static final String PLAYER_EMAIL = "player@test.com";
  private static final Long GAME_ID = 100L;
  private static final int PLAYER_ID = 2;

  @BeforeEach
  void init() {
    strategies = new HashMap<>();
    strategies.put("classicRules", classicRules);
    playService = new PlayService(
        gameService,
        playerService,
        gameStateManager,
        gameEventPublisher,
        gameStateValidator,
        trickService,
        cardService,
        participacionService
    );

    when(participacionService.existsPlayerInGame(PLAYER_EMAIL, GAME_ID)).thenReturn(true);
  }

  // ─────────────────────────────────────────────
  // playCard - 404 / 409 / 500
  // ─────────────────────────────────────────────

  @Test
  void playCardFailsIfCardNotInHand() {
    Game game = createGame();
    Player player = createPlayer();

    Round round = createPlayingRound();
    round.setHands(List.of(
        hand(),
        hand()
    ));

    GameState state = createGameState(round);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(state);
    when(playerService.findPlayerIndex(state, PLAYER_ID)).thenReturn(1);

    doNothing().when(gameStateValidator).validateGameInProgress(game);
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);

    when(cardService.getCardFromPlayerHand(round, 1, 999))
        .thenThrow(new ResponseStatusException(HttpStatus.CONFLICT, "La carta no está en tu mano"));

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> playService.playCard(PLAYER_EMAIL, GAME_ID, 999, null)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
  }

  @Test
  void playCardFailsIfNoCurrentTrick() {
    Game game = createGame();
    Player player = createPlayer();

    Round round = createPlayingRound();
    round.setCurrentTrick(null);

    round.setHands(List.of(
        hand(),
        hand(card(10))
    ));

    GameState state = createGameState(round);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(state);
    when(playerService.findPlayerIndex(state, PLAYER_ID)).thenReturn(1);

    doNothing().when(gameStateValidator).validateGameInProgress(game);
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);

    when(cardService.getCardFromPlayerHand(round, 1, 10)).thenReturn(card(10));
    when(trickService.getCurrentTrick(round))
        .thenThrow(new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La ronda no tiene una baza activa"));

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> playService.playCard(PLAYER_EMAIL, GAME_ID, 10, null)
    );

    assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, ex.getStatusCode());
  }

  @Test
  void playCardFailsIfAlreadyPlayedThisTrick() {
    Game game = createGame();
    Player player = createPlayer();

    Trick trick = Trick.builder()
        .turn(1)
        .leader(0)
        .isClosed(false)
        .plays(new ArrayList<>())
        .build();

    trick.getPlays().add(
        Play.builder()
            .order(0)
            .playerIndex(1)
            .playedCard(card(1))
            .build()
    );

    Round round = createPlayingRound();
    round.setCurrentTrick(trick);
    round.setHands(List.of(hand(), hand(card(10))));

    GameState state = createGameState(round);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(state);
    when(playerService.findPlayerIndex(state, PLAYER_ID)).thenReturn(1);

    doNothing().when(gameStateValidator).validateGameInProgress(game);
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);

    when(cardService.getCardFromPlayerHand(round, 1, 10)).thenReturn(card(10));
    when(trickService.getCurrentTrick(round)).thenReturn(trick);
    doThrow(new ResponseStatusException(HttpStatus.CONFLICT, "Ya has jugado una carta en esta baza"))
        .when(trickService).validatePlayerHasNotPlayedInCurrentTrick(trick, 1);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> playService.playCard(PLAYER_EMAIL, GAME_ID, 10, null)
    );

    assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
  }

  // ─────────────────────────────────────────────
  // playCard - 403 participation validation
  // ─────────────────────────────────────────────

  @Test
  void playCardFailsIfPlayerNotInGame() {
    when(participacionService.existsPlayerInGame(PLAYER_EMAIL, GAME_ID)).thenReturn(false);

    ResponseStatusException ex = assertThrows(
        ResponseStatusException.class,
        () -> playService.playCard(PLAYER_EMAIL, GAME_ID, 999, null)
    );

    assertEquals(HttpStatus.FORBIDDEN, ex.getStatusCode());
    assertEquals("No perteneces a esta partida", ex.getReason());
    verify(gameService, never()).findById(anyLong());
    verify(gameStateManager, never()).getGameState(anyLong());
  }

  // ─────────────────────────────────────────────
  // Success
  // ─────────────────────────────────────────────

  @Test
  void playCardRemovesCardAndAdvancesTurn() {
    Game game = createGame();
    Player player = createPlayer();

    Trick trick = emptyTrick(1);

    Round round = createPlayingRound();
    round.setTurn(1);
    round.setCurrentTrick(trick);
    round.setHands(List.of(
        hand(card(5)),
        hand(card(10))
    ));

    GameState state = createGameState(round);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(state);
    when(playerService.findPlayerIndex(state, PLAYER_ID)).thenReturn(1);

    doNothing().when(gameStateValidator).validateGameInProgress(game);
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);

    when(cardService.getCardFromPlayerHand(round, 1, 10)).thenReturn(card(10));
    when(trickService.getCurrentTrick(round)).thenReturn(trick);
    doAnswer(inv -> {
        Round r = inv.getArgument(0);
        Integer pIdx = inv.getArgument(1);
        Integer cId = inv.getArgument(2);
        r.getHands().get(pIdx).getCards().removeIf(c -> c.getId().equals(cId));
        return null;
    }).when(cardService).removeCardFromPlayerHand(any(), anyInt(), anyInt());

    playService.playCard(PLAYER_EMAIL, GAME_ID, 10, null);

    assertEquals(0, round.getHands().get(1).getCards().size());
    assertEquals(1, trick.getPlays().size());
    assertEquals(0, round.getTurn());

    verify(gameEventPublisher).publishTableStateChanged(GAME_ID);
  }

  @Test
  void playCardCompletesTrickAndMovesToNextTrick() {
    Game game = createGame();
    Player player = createPlayer();

    Trick trick = emptyTrick(1);

    trick.getPlays().add(
        Play.builder()
            .order(0)
            .playerIndex(0)
            .playedCard(card(5))
            .build()
    );

    Round round = createPlayingRound();
    round.setRoundNumber(2);
    round.setTurn(1);
    round.setCurrentTrick(trick);
    round.setHands(List.of(
        hand(),
        hand(card(10))
    ));

    GameState state = createGameState(round);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(state);
    when(playerService.findPlayerIndex(state, PLAYER_ID)).thenReturn(1);

    doNothing().when(gameStateValidator).validateGameInProgress(game);
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);

    when(cardService.getCardFromPlayerHand(round, 1, 10)).thenReturn(card(10));
    when(trickService.getCurrentTrick(round)).thenReturn(trick);
    doAnswer(inv -> {
        Round r = inv.getArgument(0);
        Integer pIdx = inv.getArgument(1);
        Integer cId = inv.getArgument(2);
        r.getHands().get(pIdx).getCards().removeIf(c -> c.getId().equals(cId));
        return null;
    }).when(cardService).removeCardFromPlayerHand(any(), anyInt(), anyInt());
    when(trickService.isTrickComplete(any(Trick.class), any(GameState.class))).thenReturn(true);
    doAnswer(inv -> {
        Round r = inv.getArgument(0);
        Trick t = inv.getArgument(1);
        t.setIsClosed(true);
        Trick newTrick = Trick.builder()
            .leader(0)
            .turn(t.getTurn() + 1)
            .isClosed(false)
            .plays(new ArrayList<>())
            .build();
        r.setCurrentTrick(newTrick);
        return null;
    }).when(trickService).finishTrick(any(), any(), any(), anyLong(), any());

    playService.playCard(PLAYER_EMAIL, GAME_ID, 10, null);

    assertNotNull(round.getCurrentTrick());
    assertEquals(2, round.getCurrentTrick().getTurn());
    assertEquals(RoundPhase.JUEGO, round.getRoundPhase());
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);
    lenient().when(classicRules.determineTrickWinner(any(Trick.class))).thenReturn(
        Play.builder().playerIndex(0).build()
    );

    playService.playCard(PLAYER_EMAIL, GAME_ID, 10, null);

    assertNotNull(round.getCurrentTrick());
    assertEquals(2, round.getCurrentTrick().getTurn());
    assertEquals(RoundPhase.JUEGO, round.getRoundPhase());
   }

   @Test
   void playCardEndsRoundAfterLastTrick() {
    Game game = createGame();
    Player player = createPlayer();

    Trick trick = emptyTrick(1);

    trick.getPlays().add(
        Play.builder()
            .order(0)
            .playerIndex(0)
            .playedCard(card(5))
            .build()
    );

    Round round = createPlayingRound();
    round.setRoundNumber(1);
    round.setTurn(1);
    round.setCurrentTrick(trick);
    round.setHands(List.of(
        hand(),
        hand(card(10))
    ));

    GameState state = createGameState(round);

    when(gameService.findById(GAME_ID)).thenReturn(game);
    when(playerService.getByEmail(PLAYER_EMAIL)).thenReturn(player);
    when(gameStateManager.getGameState(GAME_ID)).thenReturn(state);
    when(playerService.findPlayerIndex(state, PLAYER_ID)).thenReturn(1);

    doNothing().when(gameStateValidator).validateGameInProgress(game);
    doNothing().when(gameStateValidator).validateRoundInPlayingPhase(round);
    doNothing().when(gameStateValidator).validatePlayerTurn(round, 1);
    when(gameStateValidator.getCurrentRoundOrThrow(state)).thenReturn(round);

    when(cardService.getCardFromPlayerHand(round, 1, 10)).thenReturn(card(10));
    when(trickService.getCurrentTrick(round)).thenReturn(trick);
    doAnswer(inv -> {
        Round r = inv.getArgument(0);
        Integer pIdx = inv.getArgument(1);
        Integer cId = inv.getArgument(2);
        r.getHands().get(pIdx).getCards().removeIf(c -> c.getId().equals(cId));
        return null;
    }).when(cardService).removeCardFromPlayerHand(any(), anyInt(), anyInt());
    when(trickService.isTrickComplete(any(Trick.class), any(GameState.class))).thenReturn(true);
    doAnswer(inv -> {
        Round r = inv.getArgument(0);
        r.setRoundPhase(RoundPhase.PUNTUACION);
        r.setCurrentTrick(null);
        r.setTurn(null);
        return null;
    }).when(trickService).finishTrick(any(), any(), any(), anyLong(), any());
    playService.playCard(PLAYER_EMAIL, GAME_ID, 10, null);

    assertEquals(RoundPhase.PUNTUACION, round.getRoundPhase());
    assertNull(round.getCurrentTrick());
    assertNull(round.getTurn());
  }

  // ─────────────────────────────────────────────
  // Helpers
  // ─────────────────────────────────────────────

  private Game createGame() {
    Game game = mock(Game.class);
    lenient().when(game.getScoringMethod()).thenReturn(ScoringMethod.CLASSIC);
    lenient().when(game.getId()).thenReturn(GAME_ID);
    lenient().when(game.getEstado()).thenReturn(GameStateEnum.EN_CURSO);
    return game;
  }

  private Player createPlayer() {
    Player p = new Player();
    p.setId(PLAYER_ID);
    p.setEmail(PLAYER_EMAIL);
    return p;
  }

  private GameState createGameState(Round round) {
    return GameState.builder()
        .gameId(GAME_ID)
        .roundNumber(round.getRoundNumber())
        .players(List.of(
            new PlayerOnGame(1, "host", 0),
            new PlayerOnGame(PLAYER_ID, "player", 1)
        ))
        .currentRound(round)
        .build();
  }

  private Round createPlayingRound() {
    return Round.builder()
        .roundNumber(1)
        .roundPhase(RoundPhase.JUEGO)
        .turn(1)
        .leader(0)
        .wonTricks(new HashMap<>())
        .build();
  }

  private Trick emptyTrick(int turn) {
    return Trick.builder()
        .turn(turn)
        .leader(0)
        .isClosed(false)
        .plays(new ArrayList<>())
        .build();
  }

  private Hand hand(Card... cards) {
    return Hand.builder()
        .cards(new ArrayList<>(Arrays.asList(cards)))
        .build();
  }

  private Card card(int id) {
    return Card.builder()
        .id(id)
        .cardType(CardType.builder().id("ct-" + id).category(CardCategory.NUMERO).build())
        .build();
  }
}