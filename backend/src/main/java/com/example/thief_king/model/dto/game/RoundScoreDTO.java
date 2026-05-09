package com.example.thief_king.model.dto.game;

public record RoundScoreDTO(
        String alias,
        Integer bet,
        Integer wonTricks,
        Integer roundPoints,
        Integer trickBonusPoints,
        Integer accumulatedScore,
        Boolean isWinner
) {
}
