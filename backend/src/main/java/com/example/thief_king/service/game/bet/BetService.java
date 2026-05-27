package com.example.thief_king.service.game.bet;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.dto.game.BetDTO;
import com.example.thief_king.model.dto.game.BetUpdateEventDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameService;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.GameStateValidator;
import com.example.thief_king.service.participation.ParticipacionService;
import com.example.thief_king.service.player.PlayerService;

import org.springframework.transaction.annotation.Transactional;

@Service
public class BetService {

  private final GameService gameService;
  private final PlayerService playerService;
  private final GameStateManager gameStateManager;
  private final GameEventPublisher gameEventPublisher;
  private final GameStateValidator gameStateValidator;
  private final ParticipacionService participacionService;

  public BetService(
      GameService gameService,
      PlayerService playerService,
      GameStateManager gameStateManager,
      GameEventPublisher gameEventPublisher,
      GameStateValidator gameStateValidator,
      ParticipacionService participacionService
  ) {
    this.gameService = gameService;
    this.playerService = playerService;
    this.gameStateManager = gameStateManager;
    this.gameEventPublisher = gameEventPublisher;
    this.gameStateValidator = gameStateValidator;
    this.participacionService = participacionService;
  }

  @Transactional
  public void makeBet(String email, Long gameId, BetDTO dto) {
    if (!participacionService.existsPlayerInGame(email, gameId)) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No perteneces a esta partida");
    }

    Game game = gameService.findById(gameId);
    gameStateValidator.validateGameInProgress(game);

    Player player = playerService.getByEmail(email);
    GameState gameState = gameStateManager.getGameState(gameId);

    Round currentRound = gameStateValidator.getCurrentRoundOrThrow(gameState);
    gameStateValidator.validateRoundInBettingPhase(currentRound);

    Integer playerIndex = playerService.findPlayerIndex(gameState, player.getId());
    gameStateValidator.validatePlayerTurn(currentRound, playerIndex);

    initializeBetsIfNeeded(currentRound);
    validatePlayerHasNotBetYet(currentRound, playerIndex);

    int betAmount = dto.bet();
    int roundNumber = currentRound.getRoundNumber();
    int numPlayers = gameState.getPlayers().size();

    Set<Integer> inactivePlayerIds = gameState.getInactivePlayerIds();

    validateBetRange(betAmount, roundNumber);
    validateLastPlayerRestriction(currentRound, numPlayers, roundNumber, betAmount, inactivePlayerIds);

    saveBet(currentRound, playerIndex, betAmount);
    advanceRoundAfterBet(currentRound, numPlayers, playerIndex, inactivePlayerIds);

    publishBetUpdate(gameId, currentRound);
    publishRoundPhaseIfNeeded(gameId, currentRound);
  }

  public boolean areAllBetsDone(Round round, int numPlayers, Set<Integer> inactivePlayerIds) {
    return round.getBets() != null && round.getBets().size() == numPlayers - inactivePlayerIds.size();
  }

  public Integer nextPlayerWithoutBet(Round round, int numPlayers, int fromIndex, Set<Integer> inactivePlayerIds) {
    for (int i = 1; i <= numPlayers; i++) {
      int next = (fromIndex + i) % numPlayers;
      if (!round.getBets().containsKey(next) && !inactivePlayerIds.contains(next)) {
        return next;
      }
    }
    return null;
  }

  public boolean isLastPlayerToBet(Round round, int numPlayers, Set<Integer> inactivePlayerIds) {
    int activeCount = numPlayers - inactivePlayerIds.size();
    return round.getBets() != null && round.getBets().size() == activeCount - 1;
  }

  public int getPreviousBetsTotal(Round round) {
    if (round.getBets() == null || round.getBets().isEmpty()) {
      return 0;
    }
    return round.getBets().values().stream().mapToInt(Integer::intValue).sum();
  }

  private void initializeBetsIfNeeded(Round currentRound) {
    if (currentRound.getBets() == null) {
      currentRound.setBets(new HashMap<>());
    }
  }

  private void validatePlayerHasNotBetYet(Round currentRound, Integer playerIndex) {
    if (currentRound.getBets().containsKey(playerIndex)) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Ya has realizado tu apuesta en esta ronda");
    }
  }

  private void validateBetRange(int betAmount, int roundNumber) {
    if (betAmount < 0 || betAmount > roundNumber) {
      throw new ResponseStatusException(
          HttpStatus.BAD_REQUEST,
          "La apuesta debe estar entre 0 y " + roundNumber
      );
    }
  }

  private void validateLastPlayerRestriction(Round currentRound, int numPlayers, int roundNumber, int betAmount, Set<Integer> inactivePlayerIds) {
    if (!this.isLastPlayerToBet(currentRound, numPlayers, inactivePlayerIds)) {
      return;
    }

    int previousBetsTotal = this.getPreviousBetsTotal(currentRound);
    int forbiddenBet = roundNumber - previousBetsTotal;

    if (betAmount == forbiddenBet) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "No puedes realizar esa apuesta porque la suma total de apuestas coincidiría con las bazas que se juegan en la ronda"
      );
    }
  }

  private void saveBet(Round currentRound, Integer playerIndex, int betAmount) {
    currentRound.getBets().put(playerIndex, betAmount);
  }

  private void advanceRoundAfterBet(Round currentRound, int numPlayers, Integer playerIndex, Set<Integer> inactivePlayerIds) {
    if (this.areAllBetsDone(currentRound, numPlayers, inactivePlayerIds)) {
      currentRound.setRoundPhase(RoundPhase.JUEGO);
      currentRound.setTurn(currentRound.getLeader());

      currentRound.setCurrentTrick(
      Trick.builder()
          .leader(currentRound.getLeader())
          .turn(1)
          .isClosed(false)
          .plays(new ArrayList<>())
          .build()
      );
      return;
    }

    Integer nextPlayer = this.nextPlayerWithoutBet(currentRound, numPlayers, playerIndex, inactivePlayerIds);
    currentRound.setTurn(nextPlayer);
  }

  private void publishBetUpdate(Long gameId, Round currentRound) {
    gameEventPublisher.betUpdate(
        new BetUpdateEventDTO(
            gameId,
            currentRound.getRoundNumber(),
            currentRound.getRoundPhase().name(),
            currentRound.getTurn(),
            Map.copyOf(currentRound.getBets())
        )
    );
  }

  private void publishRoundPhaseIfNeeded(Long gameId, Round currentRound) {
    if (currentRound.getRoundPhase() == RoundPhase.JUEGO) {
      gameEventPublisher.roundPhase(
          gameId,
          currentRound.getRoundNumber(),
          currentRound.getRoundPhase().name()
      );
    }
  }
}