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

  public GameState crearJuego(Long partidaId, List<PlayerOnGame> jugadores, List<CardType> tipoCartas) {
    Deck mazo = Deck.crearMazoCompleto(tipoCartas);

    int numeroRonda = 1;
    Round ronda = createRound(numeroRonda, jugadores.size(), mazo);

    GameState estado = GameState.builder()
        .gameId(partidaId)
        .players(jugadores)
        .deck(mazo)
        .currentRound(ronda)
        .roundNumber(numeroRonda)
        .build();

    activeGames.put(partidaId, estado);
    return estado;
  }

  public GameState getGame(Long partidaId) {
    GameState game = activeGames.get(partidaId);
    if (game == null){
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }
    return game;
  }

  public void eliminarJuego(Long partidaId) {
    activeGames.remove(partidaId);
  }

  private Round createRound(int roundNumber, int numPlayers, Deck deck) {
  List<Hand> hands = new ArrayList<>();

  for (int i = 0; i < numPlayers; i++) {
    List<Card> playerCards = new ArrayList<>();
    for (int j = 0; j < roundNumber; j++) {
      playerCards.add(deck.robar());
    }

    hands.add(Hand.builder()
        .playerIndex(i)
        .cards(playerCards)
        .build());
  }

  int firstPlayerToBet = (roundNumber - 1) % numPlayers;

  return Round.builder()
      .roundNumber(roundNumber)
      .roundPhase(RoundPhase.APUESTAS)
      .leader(firstPlayerToBet)
      .turn(firstPlayerToBet)
      .bets(new HashMap<>())
      .currentTrick(null)
      .hands(hands)
      .results(new ArrayList<>())
      .wonTricks(new HashMap<>())
      .build();
}

  public GameState avanzarRonda(Long partidaId) {
    GameState estadoJuego = activeGames.get(partidaId);

    if (estadoJuego == null) {
      throw new IllegalArgumentException("No existe un juego activo para la partida " + partidaId);
    }

    int siguienteRonda = estadoJuego.getRoundNumber() + 1;
    int numeroJugadores = estadoJuego.getPlayers().size();

    Round nuevaRonda = createRound(
        siguienteRonda,
        numeroJugadores,
        estadoJuego.getDeck()
    );

    estadoJuego.setRoundNumber(siguienteRonda);
    estadoJuego.setCurrentRound(nuevaRonda);

    return estadoJuego;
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
