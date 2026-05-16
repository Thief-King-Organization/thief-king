package com.example.thief_king.service.game.round;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

import org.springframework.stereotype.Component;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Deck;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.enums.RoundPhase;

@Component
public class RoundFactory {
  
  public Round createRound(int roundNumber, int numPlayers, Deck deck) {
    List<Hand> hands = new ArrayList<>();

    for (int i = 0; i < numPlayers; i++) {

      List<Card> playerCards = new ArrayList<>();

      for (int j = 0; j < roundNumber; j++) {
        playerCards.add(deck.robar());
      }

      hands.add(Hand.builder()
        .playerIndex(i)
        .cards(playerCards)
        .build()
      );
    }

    int firstPlayerToBet = (roundNumber - 1) % numPlayers;

    return Round.builder()
        .roundNumber(roundNumber)
        .roundPhase(RoundPhase.REPARTO)
        .leader(firstPlayerToBet)
        .turn(null)
        .bets(new HashMap<>())
        .wonTricks(new HashMap<>())
        .hands(hands)
        .results(new ArrayList<>())
        .completedTricks(new ArrayList<>())
        .currentTrick(null)
        .summaryAcknowledgements(new HashSet<>())
        .build();
  }
}
