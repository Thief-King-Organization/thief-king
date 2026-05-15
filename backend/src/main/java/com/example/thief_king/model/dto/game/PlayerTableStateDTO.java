package com.example.thief_king.model.dto.game;

public record PlayerTableStateDTO(
    Integer playerId,
    String alias,
    Integer playerIndex,
    Integer cardsLeft,
    Integer wonTricks,
    Integer bet,
    Boolean isMe,
    Boolean isTurn,
    CardDTO cardOnTable
) {}
