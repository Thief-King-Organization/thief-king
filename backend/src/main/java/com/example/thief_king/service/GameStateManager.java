package com.example.thief_king.service;

import com.example.thief_king.model.entity.partida.*;
import com.example.thief_king.model.entity.records.JugadorEnPartida;
import com.example.thief_king.model.enums.FaseRonda;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameStateManager {

  private final ConcurrentHashMap<Long, EstadoJuego> activeGames = new ConcurrentHashMap<>();

  public EstadoJuego crearJuego(Long partidaId, List<JugadorEnPartida> jugadores, List<TipoCarta> tipoCartas) {
    Mazo mazo = Mazo.crearMazoCompleto(tipoCartas);

    int numeroRonda = 1;
    Ronda ronda = createRound(numeroRonda, jugadores.size(), mazo);

    EstadoJuego estado = EstadoJuego.builder()
        .partidaId(partidaId)
        .jugadores(jugadores)
        .mazo(mazo)
        .rondaActual(ronda)
        .numeroRonda(numeroRonda)
        .build();

    activeGames.put(partidaId, estado);
    return estado;
  }

  public EstadoJuego obtenerJuego(Long partidaId) {
    return activeGames.get(partidaId);
  }

  public void eliminarJuego(Long partidaId) {
    activeGames.remove(partidaId);
  }

  private Ronda createRound(int roundNumber, int numPlayers, Mazo deck) {
    List<Mano> hands = new ArrayList<>();

    for (int i = 0; i < numPlayers; i++) {
      List<Carta> playerCards = new ArrayList<>();
      for (int j = 0; j < roundNumber; j++) {
        playerCards.add(deck.robar());
      }

      hands.add(Mano.builder()
          .jugadorIndex(i)
          .cartas(playerCards)
          .build());
    }

    int firstPlayerToBid = (roundNumber - 1) % numPlayers;
    
    return Ronda.builder()
        .numero(roundNumber)
        .fase(FaseRonda.APUESTAS)
        .lider(firstPlayerToBid)
        .turno(firstPlayerToBid)
        .apuestas(new HashMap<>())
        .bazaActual(null)
        .manos(hands)
        .resultados(new ArrayList<>())
        .bazasGanadas(new HashMap<>())
        .build();
  }

  public EstadoJuego avanzarRonda(Long partidaId) {
    EstadoJuego estadoJuego = activeGames.get(partidaId);

    if (estadoJuego == null) {
      throw new IllegalArgumentException("No existe un juego activo para la partida " + partidaId);
    }

    int siguienteRonda = estadoJuego.getNumeroRonda() + 1;
    int numeroJugadores = estadoJuego.getJugadores().size();

    Ronda nuevaRonda = createRound(
        siguienteRonda,
        numeroJugadores,
        estadoJuego.getMazo()
    );

    estadoJuego.setNumeroRonda(siguienteRonda);
    estadoJuego.setRondaActual(nuevaRonda);

    return estadoJuego;
  }
}
