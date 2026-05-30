package com.example.thief_king.service.game;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
import com.example.thief_king.model.entity.partida.*;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.service.game.result.GameResultService;
import com.example.thief_king.service.game.round.RoundFactory;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class GameStateManager {

  private static final Logger log = LoggerFactory.getLogger(GameStateManager.class);

  private final ConcurrentHashMap<Long, GameState> activeGames = new ConcurrentHashMap<>();
  private final RoundFactory roundFactory;
  private final GameRepository gameRepository;
  private final GameResultService gameResultService;
  
  public GameStateManager(RoundFactory roundFactory, GameRepository gameRepository, GameResultService gameResultService) {
    this.roundFactory = roundFactory;
    this.gameRepository = gameRepository;
    this.gameResultService = gameResultService;
  }
  public GameState createGame(Long partidaId, List<PlayerOnGame> jugadores, List<CardType> tipoCartas) {
    Deck mazo = Deck.crearMazoCompleto(tipoCartas);

    int numeroRonda = 1;
    Round ronda = roundFactory.createRound(numeroRonda, jugadores.size(), mazo);

    GameState estado = GameState.builder()
        .gameId(partidaId)
        .players(jugadores)
        .deck(mazo)
        .currentRound(ronda)
        .roundNumber(numeroRonda)
        .cardTypes(tipoCartas)
        .build();

    activeGames.put(partidaId, estado);
    return estado;
  }

  public GameState getGameState(Long partidaId) {
    GameState game = activeGames.get(partidaId);
    if (game == null){
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }
    return game;
  }

  public void replaceCurrentRound(Long gameId, Round round) {

    GameState gameState = getGameState(gameId);

    gameState.setRoundNumber(round.getRoundNumber());
    gameState.setCurrentRound(round);
  }

  public void applyRoundScores(Long gameId, List<RoundScoreDTO> roundScores) {

    GameState gameState = getGameState(gameId);

    List<PlayerOnGame> updatedPlayers = new ArrayList<>();
    List<PlayerOnGame> players = gameState.getPlayers();

    for (int i = 0; i < players.size(); i++) {
      PlayerOnGame player = players.get(i);
      if (gameState.getInactivePlayerIds().contains(i)) {
        updatedPlayers.add(player);
        continue;
      }
      RoundScoreDTO score = roundScores.stream()
        .filter(s -> s.alias().equals(player.alias()))
        .findFirst()
        .orElse(null);

      if (score != null) {
        updatedPlayers.add(new PlayerOnGame(player.jugadorId(), player.alias(), score.accumulatedScore()));
      } else {
        log.warn("Score not found for player {} in game {}, preserving current score", player.alias(), gameId);
        updatedPlayers.add(player);
      }
    }

    gameState.setPlayers(updatedPlayers);
  }

  public void finishGame(Game game, GameState gameState) {
    game.setEstado(GameStateEnum.FINALIZADA);
    game.setEndDate(LocalDateTime.now());
    gameRepository.save(game);

    gameResultService.persistResults(game, gameState.getPlayers(), gameState.getInactivePlayerIds());

    activeGames.remove(game.getId());
  }

}
