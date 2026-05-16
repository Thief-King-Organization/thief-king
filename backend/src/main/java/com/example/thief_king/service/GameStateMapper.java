package com.example.thief_king.service;

import com.example.thief_king.model.dto.game.CardDTO;
import com.example.thief_king.model.dto.game.PlayerTableStateDTO;
import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.Hand;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GameStateMapper {

  public CardDTO toCardDTO(Card card) {
    if (card == null || card.getCardType() == null) {
      return null;
    }

    return new CardDTO(
        card.getId(),
        card.getCardType().getId(),
        card.getCardType().getCategory() != null ? card.getCardType().getCategory().name() : null,
        card.getCardType().getSuit() != null ? card.getCardType().getSuit().name() : null,
        card.getCardType().getNumber(),
        card.getCardType().getDescription()
    );
  }

  public List<CardDTO> toCardDTOList(List<Card> cards) {
    if (cards == null) {
      return List.of();
    }

    return cards.stream()
        .map(this::toCardDTO)
        .toList();
  }

  public PlayerTableStateDTO toPlayerTableStateDTO(
      PlayerOnGame player,
      Integer playerIndex,
      Hand hand,
      List<Card> visibleCards,
      Integer myPlayerIndex,
      Integer currentTurn,
      Integer bet,
      Integer wonTricks,
      CardDTO cardOnTable) {

    Integer cardsCount = (hand != null && hand.getCards() != null)
        ? hand.getCards().size()
        : 0;

    boolean isMe = playerIndex.equals(myPlayerIndex);
    boolean isTurn = playerIndex.equals(currentTurn);

    return new PlayerTableStateDTO(
        player.playerId(),
        player.alias(),
        playerIndex,
        cardsCount,
        wonTricks,
        bet,
        isMe,
        isTurn,
        cardOnTable
    );
  }
}