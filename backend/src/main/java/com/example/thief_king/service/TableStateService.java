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
    GameState gameState = gameStateManager.getGame(game.getId());
    if (gameState == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Error al obtener el estado del juego");
    }

    Round currentRound = gameState.getCurrentRound();
    if (currentRound == null) {
      throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "La partida no tiene ronda activa");
    }

    Integer myPlayerIndex = findPlayerIndex(gameState, currentPlayer.getId());
    return buildPlayerTableStates(gameState, currentRound, myPlayerIndex);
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

    List<PlayerTableStateDTO> players = new ArrayList<>();
    List<PlayerOnGame> playersInGame = estadoJuego.getPlayers();

    for (int i = 0; i < playersInGame.size(); i++) {
      PlayerOnGame player = playersInGame.get(i);
      Integer playerIndex = i;

      Hand hand = rondaActual.getHands().stream()
          .filter(m -> m.getPlayerIndex().equals(playerIndex))
          .findFirst()
          .orElseThrow(() -> new ResponseStatusException(
              HttpStatus.INTERNAL_SERVER_ERROR,
              "No se encontró la mano del jugador " + player.alias()
          ));

      // Apply visibility policy only for other players' hands, not for current player
      List<Card> visibleCards = playerIndex.equals(myPlayerIndex)
          ? hand.getCards()
          : cardVisibilityPolicy.getVisibleCards(playerIndex, hand, rondaActual);

      Integer bet = rondaActual.getBets() != null
          ? rondaActual.getBets().get(playerIndex)
          : null;

      CardDTO cardOnTable = findCardOnTableDTO(
          rondaActual.getCurrentTrick(),
          playerIndex
      );

      Integer wonTricks = rondaActual.getWonTricks() != null
          ? rondaActual.getWonTricks().getOrDefault(playerIndex, 0)
          : 0;

      PlayerTableStateDTO playerState = gameStateMapper.toPlayerTableStateDTO(
          player,
          playerIndex,
          hand,
          visibleCards,
          myPlayerIndex,
          rondaActual.getTurn(),
          bet,
          wonTricks,
          cardOnTable
      );

      players.add(playerState);
    }

    return players;
  }

  public Play findWinningPlay(Trick currentTrick) {
    if (currentTrick == null || currentTrick.getPlays() == null || currentTrick.getPlays().isEmpty()) {
      return null;
    }
    return gameRules.determineTrickWinner(currentTrick);
  }

  public CardDTO findCardOnTableDTO(Trick currentTrick, Integer jugadorIndex) {
    if (currentTrick == null || currentTrick.getPlays() == null || currentTrick.getPlays().isEmpty()) {
      return null;
    }

    return currentTrick.getPlays().stream()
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