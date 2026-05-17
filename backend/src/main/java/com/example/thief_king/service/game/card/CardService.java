package com.example.thief_king.service.game.card;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Round;

@Service
public class CardService {
  
  public Card getCardFromPlayerHand(Round currentRound, Integer playerIndex, Integer cardId) {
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

  public void removeCardFromPlayerHand(Round currentRound, Integer playerIndex, Integer cardId) {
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
}
