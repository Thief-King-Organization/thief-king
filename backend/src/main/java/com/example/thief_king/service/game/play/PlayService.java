package com.example.thief_king.service.game.play;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.GataLadronaMode;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.GameStateValidator;
import com.example.thief_king.service.game.card.CardService;
import com.example.thief_king.service.game.trick.TrickService;
import com.example.thief_king.service.participation.ParticipacionService;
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
  private final ParticipacionService participacionService;

  public PlayService(GameService gameService, PlayerService playerService, GameStateManager gameStateManager,
      GameEventPublisher gameEventPublisher, GameStateValidator gameStateValidator, TrickService trickService,
      CardService cardService, ParticipacionService participacionService) {

      this.gameService = gameService;
      this.playerService = playerService;
      this.gameStateManager = gameStateManager;
      this.gameEventPublisher = gameEventPublisher;
      this.gameStateValidator = gameStateValidator;
      this.trickService = trickService;
      this.cardService = cardService;
      this.participacionService = participacionService;
  }

  @Transactional
  public void playCard(String email, Long gameId, Integer cardId, GataLadronaMode gataLadronaMode) {
    if (!participacionService.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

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
    int nextPlayerIndex = gameState.getNextActivePlayer(playerIndex);

    currentRound.setTurn(nextPlayerIndex);
  }
}
