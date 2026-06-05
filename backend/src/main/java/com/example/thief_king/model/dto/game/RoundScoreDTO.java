package com.example.thief_king.model.dto.game;

public record RoundScoreDTO(
        String alias,
        Integer bet,
        Integer wonTricks,
        Integer roundBasePoints,
        Integer trickBonusPoints,
        Integer roundTotalPoints,
        Integer accumulatedScore,
        Boolean isWinner,
        Boolean leftGame
) {
}
