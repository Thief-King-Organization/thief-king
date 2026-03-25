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
    Ronda ronda = crearRonda(numeroRonda, jugadores.size(), mazo);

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

  private Ronda crearRonda(int numeroRonda, int numJugadores, Mazo mazo) {
    List<Mano> manos = new ArrayList<>();
    for (int i = 0; i < numJugadores; i++) {
      List<Carta> cartasJugador = new ArrayList<>();
      for (int j = 0; j < numeroRonda; j++) {
        cartasJugador.add(mazo.robar());
      }
      manos.add(Mano.builder()
          .jugadorIndex(i)
          .cartas(cartasJugador)
          .build());
    }

    return Ronda.builder()
        .numero(numeroRonda)
        .fase(FaseRonda.APUESTAS)
        .lider(0)
        .turno(0)
        .apuestas(new HashMap<>())
        .bazaActual(null)
        .manos(manos)
        .resultados(new ArrayList<>())
        .build();
  }

  public EstadoJuego avanzarRonda(Long partidaId) {
    EstadoJuego estadoJuego = activeGames.get(partidaId);

    if (estadoJuego == null) {
      throw new IllegalArgumentException("No existe un juego activo para la partida " + partidaId);
    }

    int siguienteRonda = estadoJuego.getNumeroRonda() + 1;
    int numeroJugadores = estadoJuego.getJugadores().size();

    Ronda nuevaRonda = crearRonda(
        siguienteRonda,
        numeroJugadores,
        estadoJuego.getMazo()
    );

    estadoJuego.setNumeroRonda(siguienteRonda);
    estadoJuego.setRondaActual(nuevaRonda);

    return estadoJuego;
  }
}
