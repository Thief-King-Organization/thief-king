package com.example.thief_king.service.game;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.RoundPhase;

@Component
public class GameStateValidator {
  public void validateGameInProgress(Game game) {
    if (game.getEstado() != GameStateEnum.EN_CURSO) {
      throw new ResponseStatusException(
          HttpStatus.CONFLICT,
          "La partida no está en curso"
      );
    }
  }

  public Round getCurrentRoundOrThrow(GameState gameState) {
    Round currentRound = gameState.getCurrentRound();

    if (currentRound == null) {
      throw new ResponseStatusException(
          HttpStatus.INTERNAL_SERVER_ERROR,
          "La partida no tiene una ronda activa"
      );
    }

    return currentRound;
  }

  public void validatePlayerTurn(Round currentRound, Integer playerIndex) {
    if (!playerIndex.equals(currentRound.getTurn())) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "No es tu turno");
    }
  }

  public void validateRoundInBettingPhase(Round currentRound) {
    if (currentRound.getRoundPhase() != RoundPhase.APUESTAS) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La ronda no está en fase de apuestas");
    }
  }

  public void validateRoundInPlayingPhase(Round currentRound) {
    if (currentRound.getRoundPhase() != RoundPhase.JUEGO) {
      throw new ResponseStatusException(HttpStatus.CONFLICT, "La ronda no está en fase de juego");
    }
  }
}
