package com.example.thief_king.service.game;

import java.util.List;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GataLadronaMode;
import com.example.thief_king.model.enums.roundPhase;
import com.example.thief_king.service.GameEventPublisher;
import com.example.thief_king.service.GameService;
import com.example.thief_king.service.GameStateManager;
import com.example.thief_king.service.GameStateValidator;
import com.example.thief_king.service.PlayerService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlayService {

  private final GameService gameService;
  private final PlayerService playerService;
  private final GameStateManager gameStateManager;
  private final GameEventPublisher gameEventPublisher;
  private final GameStateValidator gameStateValidator;

  public PlayService(
      GameService gameService,
      PlayerService playerService,
      GameStateManager gameStateManager,
      GameEventPublisher gameEventPublisher,
      GameStateValidator gameStateValidator
  ) {
    this.gameService = gameService;
    this.playerService = playerService;
    this.gameStateManager = gameStateManager;
    this.gameEventPublisher = gameEventPublisher;
    this.gameStateValidator = gameStateValidator;
  }

  @Transactional
  public void playCard(String email, Long gameId, Integer cardId, GataLadronaMode gataLadronaMode) {
    Game game = gameService.findById(gameId);
    gameStateValidator.validateGameInProgress(game);

    Player player = playerService.getByEmail(email);
    GameState gameState = gameStateManager.getGame(gameId);
    Round currentRound = gameStateValidator.getCurrentRoundOrThrow(gameState);
    gameStateValidator.validateRoundInPlayingPhase(currentRound);

    Integer playerIndex = gameService.findPlayerIndex(gameState, player.getId());
    gameStateValidator.validatePlayerTurn(currentRound, playerIndex);

    Card card = getCardFromPlayerHand(currentRound, playerIndex, cardId);

    Trick currentTrick = getCurrentTrickOrThrow(currentRound);
    validatePlayerHasNotPlayedInCurrentTrick(currentTrick, playerIndex);
    validateGataLadronaMode(card, gataLadronaMode);
     
    Play play = Play.builder()
        .order(currentTrick.getPlays().size())
        .playedCard(card)
        .playerIndex(playerIndex)
        .gataLadronaMode(gataLadronaMode)
        .build();
    currentTrick.getPlays().add(play);

    removeCardFromPlayerHand(currentRound, playerIndex, cardId);

    if (isTrickComplete(currentTrick, gameState)) {
      finishTrick(currentRound, currentTrick, gameState);
    } else {
      advanceTurnAfterPlay(currentRound, gameState, playerIndex);
    }

    gameEventPublisher.publishTableStateChanged(gameId);
  }

  private void validateGataLadronaMode(Card card, GataLadronaMode gataLadronaMode) {
    boolean isGataLadrona = card.getCardType().getCategory() == CardCategory.GATA_LADRONA;

    if (gataLadronaMode == null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Debe especificar el modo de Gata Ladrona al jugar una carta de ese tipo"
      );
    }

    if (!isGataLadrona && gataLadronaMode != null) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "Solo puedes elegir modo para la Gata Ladrona"
      );
    }
  }

  private Card getCardFromPlayerHand(Round currentRound, Integer playerIndex, Integer cardId) {
    return currentRound.getHands()
        .get(playerIndex)
        .getCards()
        .stream()
        .filter(card -> card.getId().equals(cardId))
        .findFirst()
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.CONFLICT,
            "La carta jugada no está en la mano del jugador"
        ));
  }

  private Trick getCurrentTrickOrThrow(Round currentRound) {
    Trick currentTrick = currentRound.getCurrentTrick();

    if (currentTrick == null) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "La ronda no tiene una baza activa"
      );
    }

    return currentTrick;
  }

  private void validatePlayerHasNotPlayedInCurrentTrick(Trick currentTrick, Integer playerIndex) {
    boolean alreadyPlayed = currentTrick.getPlays()
        .stream()
        .anyMatch(play -> play.getPlayerIndex().equals(playerIndex));

    if (alreadyPlayed) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "El jugador ya ha jugado una carta en esta baza"
      );
    }
  }

  private void removeCardFromPlayerHand(Round currentRound, Integer playerIndex, Integer cardId) {
    boolean removed = currentRound.getHands()
        .get(playerIndex)
        .getCards()
        .removeIf(card -> card.getId().equals(cardId));

    if (!removed) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "No se pudo eliminar la carta de la mano del jugador"
      );
    }
  }

  private boolean isTrickComplete(Trick currentTrick, GameState gameState) {
    return currentTrick.getPlays().size() == gameState.getPlayers().size();
  }

  private void advanceTurnAfterPlay(Round currentRound, GameState gameState, Integer playerIndex) {
    int numPlayers = gameState.getPlayers().size();
    int nextPlayerIndex = (playerIndex + 1) % numPlayers;

    currentRound.setTurn(nextPlayerIndex);
  }

  private void finishTrick(Round currentRound, Trick currentTrick, GameState gameState) {
    Integer winnerIndex = calculateTrickWinner(currentTrick);

    incrementTricksWon(currentRound, winnerIndex);

    currentTrick.setIsClosed(true);

    currentRound.setLeader(winnerIndex);
    currentRound.setTurn(winnerIndex);

    boolean lastTrickOfRound = currentTrick.getTurn() >= currentRound.getRoundNumber();

    if (lastTrickOfRound) {
        currentRound.setCurrentTrick(null);
        currentRound.setTurn(null);
        currentRound.setRoundPhase(RoundPhase.PUNTUACION);
        return;
    }

    currentRound.setCurrentTrick(
        Trick.builder()
            .leader(winnerIndex)
            .turn(currentTrick.getTurn() + 1)
            .isClosed(false)
            .plays(new ArrayList<>())
            .build()
    );
  }

  private Integer calculateTrickWinner(Trick trick) {
    List<Play> plays = trick.getPlays();

    if (plays.isEmpty()) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "No se puede calcular el ganador de una baza sin jugadas"
      );
    }

    return plays.stream()
        .max(Comparator.comparingInt(play -> getCardValue(play.getPlayedCard())))
        .map(Play::getPlayerIndex)
        .orElseThrow(() -> new ResponseStatusException(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "No se pudo calcular el ganador de la baza"
        ));
  }

  private int getCardValue(Card card) {
    if (card.getCardType().getNumber() == null) {
      return 0;
    }

    return card.getCardType().getNumber();
  }

  private void incrementTricksWon(Round currentRound, Integer winnerIndex) {
    if (currentRound.getWonTricks() == null) {
        currentRound.setWonTricks(new HashMap<>());
    }

    Integer currentWins = currentRound.getWonTricks().getOrDefault(winnerIndex, 0);
        currentRound.getWonTricks().put(winnerIndex, currentWins + 1);
  }

  /* private boolean roundHasFinished(Round currentRound) {
    return currentRound.getHands()
        .stream()
        .allMatch(hand -> hand.getCards().isEmpty());
  }

  private void finishRound(Round currentRound, GameState gameState) {
    currentRound.setCurrentTrick(null);
    currentRound.setTurn(null);

    // Aquí deberías cambiar la fase, calcular puntuaciones
    // y preparar la siguiente ronda si procede.
    //
    // Ejemplo:
    // currentRound.setPhase(RoundPhase.FINISHED);
    // scoreService.calculateRoundScore(currentRound);
    // roundService.startNextRoundIfNeeded(gameState);
  } */
}
