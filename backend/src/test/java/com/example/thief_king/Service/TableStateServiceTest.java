package com.example.thief_king.service;

import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.Suit;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.visibility.CardVisibilityPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TableStateServiceTest {

  @Mock
  private GameStateManager gameStateManager;

  @Mock
  private CardVisibilityPolicy cardVisibilityPolicy;

  @Mock
  private GameRulesInterface gameRules;

  @Mock
  private GameStateMapper gameStateMapper;

  private TableStateService tableStateService;

  @BeforeEach
  void setUp() {
    tableStateService = new TableStateService(
        gameStateManager,
        cardVisibilityPolicy,
        gameRules,
        gameStateMapper
    );
  }

  @Test
  void buildPlayerTableStates_devuelve_3_jugadores() {
    // GIVEN
    Game game = createGame(1L);
    Player currentPlayer = createPlayer(100);

    GameState gameState = createGameStateWith3Players();
    when(gameStateManager.getGame(game.getId())).thenReturn(gameState);

    // Mock visibility policy para cada jugador
    when(cardVisibilityPolicy.getVisibleCards(anyInt(), any(Hand.class), any(Round.class)))
        .thenReturn(createTestCards("TEST"));

    // Mock gameStateMapper
    when(gameStateMapper.toPlayerTableStateDTO(any(), anyInt(), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenAnswer(invocation -> {
          PlayerOnGame player = invocation.getArgument(0);
          Integer playerIndex = invocation.getArgument(1);
          return new PlayerTableStateDTO(
              player.playerId(),
              player.alias(),
              playerIndex,
              3,
              0,
              2,
              playerIndex.equals(0),
              false,
              null
          );
        });

    // WHEN
    List<PlayerTableStateDTO> result = tableStateService.buildPlayerTableStates(game, currentPlayer);

    // THEN
    assertEquals(3, result.size());
    assertNotNull(result.get(0));
    assertNotNull(result.get(1));
    assertNotNull(result.get(2));
  }

  @Test
  void playerIndex_0_ve_GATA() {
    // GIVEN
    Game game = createGame(1L);
    Player currentPlayer = createPlayer(101); // Not player 0, so visibility is applied to player 0

    GameState gameState = createGameStateWith3Players();
    when(gameStateManager.getGame(game.getId())).thenReturn(gameState);

    // Player index 0 should see GATA_LADRONA
    CardType gataType = createCardType("GATA_LADRONA", CardCategory.GATA_LADRONA, 14);
    Card gataCard = createCard(-999, gataType);
    List<Card> gataCards = List.of(gataCard);

    when(cardVisibilityPolicy.getVisibleCards(eq(0), any(Hand.class), any(Round.class)))
        .thenReturn(gataCards);

    // Other players get regular cards (player 1 is current player, so only player 2 needs visibility)
    CardType regularType = createCardType("NEGRO_1", CardCategory.NUMERO, 1);
    Card regularCard = createCard(1, regularType);
    when(cardVisibilityPolicy.getVisibleCards(eq(2), any(Hand.class), any(Round.class)))
        .thenReturn(List.of(regularCard));

    // Stub toCardDTO to return proper CardDTO based on input card
    when(gameStateMapper.toCardDTO(any())).thenAnswer(invocation -> {
      Card card = invocation.getArgument(0);
      return new CardDTO(
          card.getId(),
          card.getCardType().getId(),
          card.getCardType().getCategory().name(),
          card.getCardType().getSuit().name(),
          card.getCardType().getNumber(),
          card.getCardType().getDescription()
      );
    });

    // Catch-all stub for non-zero player indices
    when(gameStateMapper.toPlayerTableStateDTO(any(), anyInt(), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenReturn(new PlayerTableStateDTO(
            100, "Player1", 0, 3, 0, 2, false, false, null
        ));

    // Mock gameStateMapper to return correct visible cards for player 0
    when(gameStateMapper.toPlayerTableStateDTO(any(), eq(0), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenAnswer(invocation -> {
          PlayerOnGame player = invocation.getArgument(0);
          List<Card> visibleCards = invocation.getArgument(3);
          CardDTO firstCard = visibleCards != null && !visibleCards.isEmpty()
              ? gameStateMapper.toCardDTO(visibleCards.get(0))
              : null;
          return new PlayerTableStateDTO(
              player.playerId(),
              player.alias(),
              0,
              3,
              0,
              2,
              true,
              false,
              firstCard
          );
        });

    // WHEN
    List<PlayerTableStateDTO> result = tableStateService.buildPlayerTableStates(game, currentPlayer);

    // THEN
    PlayerTableStateDTO player0 = result.get(0);
    assertEquals("GATA_LADRONA", player0.cardOnTable().typeId());
  }

  @Test
  void playerIndex_1_ve_VIUDA_NEGRA_1() {
    // GIVEN
    Game game = createGame(1L);
    Player currentPlayer = createPlayer(100);

    GameState gameState = createGameStateWith3Players();
    when(gameStateManager.getGame(game.getId())).thenReturn(gameState);

    // Player index 1 should see VIUDA_NEGRA_1
    CardType widow1Type = createCardType("VIUDA_NEGRA_1", CardCategory.VIUDA_NEGRA, 14);
    Card widow1Card = createCard(-999, widow1Type);
    List<Card> widow1Cards = List.of(widow1Card);

    // Catch-all for other player indices (before specific stub)
    when(cardVisibilityPolicy.getVisibleCards(anyInt(), any(Hand.class), any(Round.class)))
        .thenReturn(createTestCards("TEST"));

    when(cardVisibilityPolicy.getVisibleCards(eq(1), any(Hand.class), any(Round.class)))
        .thenReturn(widow1Cards);

    // Stub toCardDTO to return proper CardDTO based on input card
    when(gameStateMapper.toCardDTO(any())).thenAnswer(invocation -> {
      Card card = invocation.getArgument(0);
      return new CardDTO(
          card.getId(),
          card.getCardType().getId(),
          card.getCardType().getCategory().name(),
          card.getCardType().getSuit().name(),
          card.getCardType().getNumber(),
          card.getCardType().getDescription()
      );
    });

    // Catch-all stub for non-player-1 indices
    when(gameStateMapper.toPlayerTableStateDTO(any(), anyInt(), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenReturn(new PlayerTableStateDTO(
            100, "Player1", 0, 3, 0, 2, false, false, null
        ));

    // Mock gameStateMapper for player 1
    when(gameStateMapper.toPlayerTableStateDTO(any(), eq(1), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenAnswer(invocation -> {
          PlayerOnGame player = invocation.getArgument(0);
          List<Card> visibleCards = invocation.getArgument(3);
          CardDTO firstCard = visibleCards != null && !visibleCards.isEmpty()
              ? gameStateMapper.toCardDTO(visibleCards.get(0))
              : null;
          return new PlayerTableStateDTO(
              player.playerId(),
              player.alias(),
              1,
              3,
              0,
              2,
              false,
              false,
              firstCard
          );
        });

    // WHEN
    List<PlayerTableStateDTO> result = tableStateService.buildPlayerTableStates(game, currentPlayer);

    // THEN
    PlayerTableStateDTO player1 = result.get(1);
    assertEquals("VIUDA_NEGRA_1", player1.cardOnTable().typeId());
  }

  @Test
  void playerIndex_2_ve_VIUDA_NEGRA_2() {
    // GIVEN
    Game game = createGame(1L);
    Player currentPlayer = createPlayer(100);

    GameState gameState = createGameStateWith3Players();
    when(gameStateManager.getGame(game.getId())).thenReturn(gameState);

    // Player index 2 should see VIUDA_NEGRA_2
    CardType widow2Type = createCardType("VIUDA_NEGRA_2", CardCategory.VIUDA_NEGRA, 14);
    Card widow2Card = createCard(-999, widow2Type);
    List<Card> widow2Cards = List.of(widow2Card);

    // Catch-all for other player indices (before specific stub)
    when(cardVisibilityPolicy.getVisibleCards(anyInt(), any(Hand.class), any(Round.class)))
        .thenReturn(createTestCards("TEST"));

    when(cardVisibilityPolicy.getVisibleCards(eq(2), any(Hand.class), any(Round.class)))
        .thenReturn(widow2Cards);

    // Stub toCardDTO to return proper CardDTO based on input card
    when(gameStateMapper.toCardDTO(any())).thenAnswer(invocation -> {
      Card card = invocation.getArgument(0);
      return new CardDTO(
          card.getId(),
          card.getCardType().getId(),
          card.getCardType().getCategory().name(),
          card.getCardType().getSuit().name(),
          card.getCardType().getNumber(),
          card.getCardType().getDescription()
      );
    });

    // Catch-all stub for non-player-2 indices
    when(gameStateMapper.toPlayerTableStateDTO(any(), anyInt(), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenReturn(new PlayerTableStateDTO(
            100, "Player1", 0, 3, 0, 2, false, false, null
        ));

    // Mock gameStateMapper for player 2
    when(gameStateMapper.toPlayerTableStateDTO(any(), eq(2), any(), any(), anyInt(), anyInt(), any(), anyInt(), any()))
        .thenAnswer(invocation -> {
          PlayerOnGame player = invocation.getArgument(0);
          List<Card> visibleCards = invocation.getArgument(3);
          CardDTO firstCard = visibleCards != null && !visibleCards.isEmpty()
              ? gameStateMapper.toCardDTO(visibleCards.get(0))
              : null;
          return new PlayerTableStateDTO(
              player.playerId(),
              player.alias(),
              2,
              3,
              0,
              2,
              false,
              false,
              firstCard
          );
        });

    // WHEN
    List<PlayerTableStateDTO> result = tableStateService.buildPlayerTableStates(game, currentPlayer);

    // THEN
    PlayerTableStateDTO player2 = result.get(2);
    assertEquals("VIUDA_NEGRA_2", player2.cardOnTable().typeId());
  }

  // Helper methods

  private Game createGame(Long id) {
    return Game.builder().id(id).build();
  }

  private Player createPlayer(Integer id) {
    Player player = new Player();
    player.setId(id);
    player.setEmail("test@test.com");
    return player;
  }

  private GameState createGameStateWith3Players() {
    List<PlayerOnGame> players = List.of(
        new PlayerOnGame(100, "Player1", 0),
        new PlayerOnGame(101, "Player2", 0),
        new PlayerOnGame(102, "Player3", 0)
    );

    List<Hand> hands = new ArrayList<>();
    hands.add(createHand(0));
    hands.add(createHand(1));
    hands.add(createHand(2));

    Round round = new Round();
    round.setHands(hands);
    round.setBets(Map.of(0, 2, 1, 2, 2, 2));
    round.setWonTricks(Map.of(0, 0, 1, 0, 2, 0));
    round.setTurn(0);

    GameState gameState = new GameState();
    gameState.setPlayers(players);
    gameState.setCurrentRound(round);
    return gameState;
  }

  private Hand createHand(int playerIndex) {
    Hand hand = new Hand();
    hand.setPlayerIndex(playerIndex);
    List<Card> cards = new ArrayList<>();
    CardType type = createCardType("NEGRO_" + playerIndex, CardCategory.NUMERO, 1);
    cards.add(createCard(playerIndex * 10 + 1, type));
    cards.add(createCard(playerIndex * 10 + 2, type));
    cards.add(createCard(playerIndex * 10 + 3, type));
    hand.setCards(cards);
    return hand;
  }

  private Card createCard(Integer id, CardType type) {
    return Card.builder().id(id).cardType(type).build();
  }

  private CardType createCardType(String id, CardCategory category, Integer number) {
    CardType type = new CardType();
    type.setId(id);
    type.setCategory(category);
    type.setSuit(Suit.NEGRO);
    type.setNumber(number);
    type.setDescription("Test card " + id);
    return type;
  }

  private List<Card> createTestCards(String prefix) {
    CardType type = createCardType(prefix + "_1", CardCategory.NUMERO, 1);
    return List.of(createCard(1, type), createCard(2, type), createCard(3, type));
  }
}