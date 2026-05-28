package com.example.thief_king.service.game.leave;

import com.example.thief_king.model.dto.game.PlayerLeftGameEventDTO;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.model.entity.partida.*;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;

import com.example.thief_king.repository.GameRepository;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.player.PlayerService;
import com.example.thief_king.service.participation.ParticipacionService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class LeaveGameService {

  private static final String PARTIDA_NO_ENCONTRADA = "Partida no encontrada";
  private static final String USUARIO_NO_ENCONTRADO = "Usuario no encontrado";

  private final GameRepository gameRepository;
  private final PlayerService playerService;
  private final GameStateManager gameStateManager;
  private final GameEventPublisher gameEventPublisher;
  private final ParticipacionService participacionService;

  public LeaveGameService(GameRepository gameRepository, PlayerService playerService,
                          GameStateManager gameStateManager, GameEventPublisher gameEventPublisher,
                          ParticipacionService participacionService) {
    this.gameRepository = gameRepository;
    this.playerService = playerService;
    this.gameStateManager = gameStateManager;
    this.gameEventPublisher = gameEventPublisher;
    this.participacionService = participacionService;
  }

  @Transactional
  public void leaveGame(String email, Long gameId) {
    Game game = findGameOrThrow(gameId);
    validateGameInProgress(game);
    Player player = findPlayerOrThrow(email);
    validatePlayerInGame(player, gameId);

    GameState gameState = gameStateManager.getGameState(gameId);
    Round currentRound = gameState.getCurrentRound();

    int playerIndex = findPlayerIndexOrThrow(gameState, player);
    returnCardsToDeck(playerIndex, currentRound, gameState);
    markPlayerInactive(gameState, playerIndex);
    // Delete participation so player can create/join new games
    participacionService.deleteById(new ParticipationId(player.getId(), gameId));
    handlePhaseTransition(currentRound, playerIndex, gameState);

    // 10. Auto-finish game if active players drop below minimum
    if (gameState.getActivePlayerCount() < 3) {
        gameStateManager.finishGame(game, gameState);
        gameEventPublisher.roundPhase(gameId, currentRound.getRoundNumber(), "GAME_FINISHED");
    }

    // 11. Emit events
    gameEventPublisher.playerLeftGame(new PlayerLeftGameEventDTO(
        gameId, player.getId(), player.getAlias(), playerIndex, gameState.getActivePlayerCount()
    ));
    gameEventPublisher.publishTableStateChanged(gameId);
  }

  // ──────────────────────────────────────────────────
  // Private helpers
  // ──────────────────────────────────────────────────

  private Game findGameOrThrow(Long gameId) {
    return gameRepository.findById(gameId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, PARTIDA_NO_ENCONTRADA));
  }

  private void validateGameInProgress(Game game) {
    if (game.getEstado() != GameStateEnum.EN_CURSO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La partida no está en curso");
    }
  }

  private Player findPlayerOrThrow(String email) {
    return playerService.getJugadorByEmail(email)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, USUARIO_NO_ENCONTRADO));
  }

  private void validatePlayerInGame(Player player, Long gameId) {
    if (!participacionService.existsById(
        new com.example.thief_king.model.entity.lobby.ParticipationId(player.getId(), gameId)
    ).booleanValue()) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No estás en esta partida");
    }
  }

  private int findPlayerIndexOrThrow(GameState gameState, Player player) {
    List<com.example.thief_king.model.entity.records.PlayerOnGame> players = gameState.getPlayers();
    for (int i = 0; i < players.size(); i++) {
      if (players.get(i).jugadorId().equals(player.getId())) {
        return i;
      }
    }
    throw new ResponseStatusException(HttpStatus.CONFLICT, "No se encontró al jugador en la partida");
  }

  private void returnCardsToDeck(int playerIndex, Round currentRound, GameState gameState) {
    if (currentRound.getHands() != null) {
      currentRound.getHands().stream()
          .filter(h -> h.getPlayerIndex().equals(playerIndex))
          .findFirst()
          .ifPresent(hand -> {
            List<Card> cards = hand.getCards();
            if (cards != null && !cards.isEmpty()) {
              gameState.getDeck().addCards(cards);
              cards.clear();
            }
          });
    }
  }

  private void markPlayerInactive(GameState gameState, int playerIndex) {
    gameState.getInactivePlayerIds().add(playerIndex);
  }

  private void handlePhaseTransition(Round currentRound, int playerIndex, GameState gameState) {
    if (currentRound.getRoundPhase() == RoundPhase.APUESTAS) {
      reassignLeaderOrKeep(currentRound, playerIndex, gameState, true);
    } else if (currentRound.getRoundPhase() == RoundPhase.REPARTO) {
      reassignLeaderOrKeep(currentRound, playerIndex, gameState, false);
    } else if (currentRound.getRoundPhase() == RoundPhase.JUEGO
        && currentRound.getTurn() != null
        && currentRound.getTurn().equals(playerIndex)) {
      currentRound.setTurn(gameState.getNextActivePlayer(playerIndex));
    }
  }

  private void reassignLeaderOrKeep(Round round, int playerIndex, GameState gameState, boolean clearBets) {
    if (clearBets && round.getBets() != null) {
      round.getBets().clear();
    }
    Integer leader = round.getLeader();
    if (leader != null && leader.equals(playerIndex)) {
      int newLeader = gameState.getNextActivePlayer(playerIndex);
      round.setLeader(newLeader);
      round.setTurn(newLeader);
    } else {
      round.setTurn(leader);
    }
  }

}
