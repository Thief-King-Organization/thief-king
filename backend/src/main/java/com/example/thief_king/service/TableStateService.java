package com.example.thief_king.service;

import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.CardTypeRepository;
import com.example.thief_king.service.game.ScoreService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.visibility.CardVisibilityPolicy;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.ArrayList;
import java.util.List;

@Service
public class TableStateService {

  private final GameStateManager gameStateManager;
  private final CardVisibilityPolicy cardVisibilityPolicy;
  private final GameRulesInterface gameRules;
  private final GameStateMapper gameStateMapper;

  public TableStateService(
      GameStateManager gameStateManager,
      CardVisibilityPolicy cardVisibilityPolicy,
      GameRulesInterface gameRules,
      GameStateMapper gameStateMapper) {
    this.gameStateManager = gameStateManager;
    this.cardVisibilityPolicy = cardVisibilityPolicy;
    this.gameRules = gameRules;
    this.gameStateMapper = gameStateMapper;
  }

  public List<PlayerTableStateDTO> buildPlayerTableStates(Game game, Player currentPlayer) {
    GameState estadoJuego = gameStateManager.getGame(game.getId());
    if (estadoJuego == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Round rondaActual = estadoJuego.getCurrentRound();
    if (rondaActual == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene ronda activa");
    }

    Integer myPlayerIndex = findPlayerIndex(estadoJuego, currentPlayer.getId());
    return buildPlayerTableStates(estadoJuego, rondaActual, myPlayerIndex);
  }

  private Integer findPlayerIndex(GameState estadoJuego, Integer jugadorId) {
    for (int i = 0; i < estadoJuego.getPlayers().size(); i++) {
      if (estadoJuego.getPlayers().get(i).playerId().equals(jugadorId)) {
        return i;
      }
    }
    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "El jugador no pertenece a esta partida");
  }

  private List<PlayerTableStateDTO> buildPlayerTableStates(
      GameState estadoJuego, Round rondaActual, Integer myPlayerIndex) {

    List<PlayerTableStateDTO> jugadores = new ArrayList<>();
    List<PlayerOnGame> jugadoresEnPartida = estadoJuego.getPlayers();

    for (int i = 0; i < jugadoresEnPartida.size(); i++) {
      PlayerOnGame jugador = jugadoresEnPartida.get(i);
      Integer jugadorIndex = i;

      Hand mano = rondaActual.getHands().stream()
          .filter(m -> m.getPlayerIndex().equals(jugadorIndex))
          .findFirst()
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No se encontró la mano del jugador " + jugador.alias()
          ));

      // Apply visibility policy only for other players' hands, not for current player
      List<Card> visibleCards = jugadorIndex.equals(myPlayerIndex)
          ? mano.getCards()
          : cardVisibilityPolicy.getVisibleCards(jugadorIndex, mano, rondaActual);

      Integer apuesta = rondaActual.getBets() != null
          ? rondaActual.getBets().get(jugadorIndex)
          : null;

      CardDTO cartaEnMesa = findCartaEnMesaDTO(
          rondaActual.getCurrentTrick(),
          jugadorIndex
      );

      Integer wonTricks = rondaActual.getWonTricks() != null
          ? rondaActual.getWonTricks().getOrDefault(jugadorIndex, 0)
          : 0;

      PlayerTableStateDTO playerState = gameStateMapper.toPlayerTableStateDTO(
          jugador,
          jugadorIndex,
          mano,
          visibleCards,
          myPlayerIndex,
          rondaActual.getTurn(),
          apuesta,
          wonTricks,
          cartaEnMesa
      );

      jugadores.add(playerState);
    }

    return jugadores;
  }

  public Play findWinningPlay(Trick currentTrick) {
    if (currentTrick == null || currentTrick.getPlays() == null || currentTrick.getPlays().isEmpty()) {
      return null;
    }
    return gameRules.determineTrickWinner(currentTrick);
  }

  public CardDTO findCartaEnMesaDTO(Trick bazaActual, Integer jugadorIndex) {
    if (bazaActual == null || bazaActual.getPlays() == null || bazaActual.getPlays().isEmpty()) {
      return null;
    }

    return bazaActual.getPlays().stream()
        .filter(jugada -> jugadorIndex.equals(jugada.getPlayerIndex()))
        .map(Play::getPlayedCard)
        .map(gameStateMapper::toCardDTO)
        .findFirst()
        .orElse(null);
  }

  public List<CardDTO> getVisibleHand(Integer playerIndex, Hand hand, Round round) {
    List<Card> visibleCards = cardVisibilityPolicy.getVisibleCards(playerIndex, hand, round);
    return gameStateMapper.toCardDTOList(visibleCards);
  }
}