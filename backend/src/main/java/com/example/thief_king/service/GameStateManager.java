package com.example.thief_king.service;

import com.example.thief_king.model.entity.partida.*;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.RoundPhase;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameStateManager {

  private final ConcurrentHashMap<Long, GameState> activeGames = new ConcurrentHashMap<>();

  public GameState createGame(Long gameId, List<PlayerOnGame> players, List<CardType> cardTypes) {
    Deck deck = Deck.createFullDeck(cardTypes);

    int roundNumber = 1;
    Round round = createRound(roundNumber, players.size(), deck);

    GameState gameState = GameState.builder()
        .gameId(gameId)
        .players(players)
        .deck(deck)
        .currentRound(round)
        .roundNumber(roundNumber)
        .build();

    activeGames.put(gameId, gameState);
    return gameState;
  }

  public GameState getGame(Long gameId) {
    GameState game = activeGames.get(gameId);
    if (game == null){
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }
    return game;
  }

  public void deleteGame(Long gameId) {
    activeGames.remove(gameId);
  }

  private Round createRound(int roundNumber, int numPlayers, Deck deck) {
  List<Hand> hands = new ArrayList<>();

  for (int i = 0; i < numPlayers; i++) {
    List<Card> playerCards = new ArrayList<>();
    for (int j = 0; j < roundNumber; j++) {
      playerCards.add(deck.draw());
    }

    hands.add(Hand.builder()
        .playerIndex(i)
        .cards(playerCards)
        .build());
  }

  int firstPlayerToBet = (roundNumber - 1) % numPlayers;

  return Round.builder()
      .roundNumber(roundNumber)
      .roundPhase(RoundPhase.BETS)
      .leader(firstPlayerToBet)
      .turn(firstPlayerToBet)
      .bets(new HashMap<>())
      .currentTrick(null)
      .hands(hands)
      .results(new ArrayList<>())
      .wonTricks(new HashMap<>())
      .build();
}

  public GameState advanceRound(Long gameId) {
    GameState gameState = activeGames.get(gameId);

    if (gameState == null) {
      throw new IllegalArgumentException("No existe un juego activo para la partida " + gameId);
    }

    int nextRound = gameState.getRoundNumber() + 1;
    int numPlayers = gameState.getPlayers().size();

    Round newRound = createRound(
        nextRound,
        numPlayers,
        gameState.getDeck()
    );

    gameState.setRoundNumber(nextRound);
    gameState.setCurrentRound(newRound);

    return gameState;
  }

  public boolean areAllBetsDone(Round round, int numPlayers) {
    return round.getBets() != null && round.getBets().size() == numPlayers;
  }

  public Integer nextPlayerWithoutBet(Round round, int numPlayers, int fromIndex) {
    for (int i = 1; i <= numPlayers; i++) {
      int next = (fromIndex + i) % numPlayers;
      if (!round.getBets().containsKey(next)) {
        return next;
      }
    }
    return null;
  }

  public boolean isLastPlayerToBet(Round round, int numPlayers) {
    return round.getBets() != null && round.getBets().size() == numPlayers - 1;
  }

  public int getPreviousBetsTotal(Round round) {
    if (round.getBets() == null || round.getBets().isEmpty()) {
      return 0;
    }
    return round.getBets().values().stream().mapToInt(Integer::intValue).sum();
  }
}
