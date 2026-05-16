package com.example.thief_king.service.game.play;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.dto.game.RoundScoreDTO;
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
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.GameStateValidator;
import com.example.thief_king.service.game.card.CardService;
import com.example.thief_king.service.game.round.RoundService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.score.ScoreService;
import com.example.thief_king.service.game.trick.TrickService;
import com.example.thief_king.service.player.PlayerService;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlayService {

  private final GameService gameService;
  private final PlayerService playerService;
  private final GameStateManager gameStateManager;
  private final GameEventPublisher gameEventPublisher;
  private final GameStateValidator gameStateValidator;
  private final TrickService trickService;
  private final CardService cardService;

  public PlayService(GameService gameService, PlayerService playerService, GameStateManager gameStateManager,
      GameEventPublisher gameEventPublisher, GameStateValidator gameStateValidator, TrickService trickService,
      CardService cardService) {

      this.gameService = gameService;
      this.playerService = playerService;
      this.gameStateManager = gameStateManager;
      this.gameEventPublisher = gameEventPublisher;
      this.gameStateValidator = gameStateValidator;
      this.trickService = trickService;
      this.cardService = cardService;
  }

  @Transactional
  public void playCard(String email, Long gameId, Integer cardId, GataLadronaMode gataLadronaMode) {
    Game game = gameService.findById(gameId);
    gameStateValidator.validateGameInProgress(game);

    Player player = playerService.getByEmail(email);
    GameState gameState = gameStateManager.getGameState(gameId);
    Round currentRound = gameStateValidator.getCurrentRoundOrThrow(gameState);
    gameStateValidator.validateRoundInPlayingPhase(currentRound);

    Integer playerIndex = playerService.findPlayerIndex(gameState, player.getId());
    gameStateValidator.validatePlayerTurn(currentRound, playerIndex);

    Card card = cardService.getCardFromPlayerHand(currentRound, playerIndex, cardId);

    Trick currentTrick = trickService.getCurrentTrick(currentRound);
    trickService.validatePlayerHasNotPlayedInCurrentTrick(currentTrick, playerIndex);
    validateGataLadronaMode(card, gataLadronaMode);
     
    Play play = Play.builder()
        .order(currentTrick.getPlays().size())
        .playedCard(card)
        .playerIndex(playerIndex)
        .gataLadronaMode(gataLadronaMode)
        .build();
    currentTrick.getPlays().add(play);

    cardService.removeCardFromPlayerHand(currentRound, playerIndex, cardId);

    if (trickService.isTrickComplete(currentTrick, gameState)) {
      trickService.finishTrick(currentRound, currentTrick, gameState, gameId, game);
    } else {
      advanceTurnAfterPlay(currentRound, gameState, playerIndex);
    }

    gameEventPublisher.publishTableStateChanged(gameId);
  }

  private void validateGataLadronaMode(Card card, GataLadronaMode gataLadronaMode) {
    boolean isGataLadrona = card.getCardType().getCategory() == CardCategory.GATA_LADRONA;

    if (isGataLadrona && gataLadronaMode == null) {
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

  private void advanceTurnAfterPlay(Round currentRound, GameState gameState, Integer playerIndex) {
    int numPlayers = gameState.getPlayers().size();
    int nextPlayerIndex = (playerIndex + 1) % numPlayers;

    currentRound.setTurn(nextPlayerIndex);
  }

  public Play getLastPlay(Trick currentTrick) {
    if (currentTrick == null || currentTrick.getPlays().isEmpty() || currentTrick.getPlays() == null) {
      return null;
    }

    return currentTrick.getPlays().stream().max(Comparator.comparing(Play::getOrder)).orElse(null);
  }
}
