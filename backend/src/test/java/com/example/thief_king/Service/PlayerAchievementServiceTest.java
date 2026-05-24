package com.example.thief_king.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.example.thief_king.model.dto.AchievementDTO;
import com.example.thief_king.service.player.stats.PlayerAchievementService;

class PlayerAchievementServiceTest {

    private final PlayerAchievementService playerAchievementService =
            new PlayerAchievementService();

    @Test
    void buildAchievementsWithNoStatsReturnsAllAchievementsLocked() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        0,
                        0,
                        0,
                        0.0,
                        0
                );

        assertThat(achievements)
                .isNotEmpty()
                .allMatch(achievement -> !achievement.unlocked());
    }

    @Test
    void buildAchievementsUnlocksFirstGameWhenPlayerHasPlayedOneGame() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        1,
                        0,
                        0,
                        0.0,
                        0
                );

        assertAchievementUnlocked(achievements, "FIRST_GAME");
        assertAchievementLocked(achievements, "FIRST_WIN");
    }

    @Test
    void buildAchievementsUnlocksFirstWinWhenPlayerHasOneWin() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        1,
                        1,
                        50,
                        100.0,
                        1
                );

        assertAchievementUnlocked(achievements, "FIRST_GAME");
        assertAchievementUnlocked(achievements, "FIRST_WIN");
    }

    @Test
    void buildAchievementsUnlocksVeteranThiefWhenPlayerHasTenGames() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        10,
                        2,
                        120,
                        20.0,
                        2
                );

        assertAchievementUnlocked(achievements, "VETERAN_THIEF");
    }

    @Test
    void buildAchievementsUnlocksHighScoreWhenBestScoreIsAtLeastTwoHundred() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        3,
                        1,
                        200,
                        33.3,
                        1
                );

        assertAchievementUnlocked(achievements, "HIGH_SCORE");
    }

    @Test
    void buildAchievementsUnlocksPodiumHunterWhenPlayerHasThreePodiums() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        5,
                        1,
                        140,
                        20.0,
                        3
                );

        assertAchievementUnlocked(achievements, "PODIUM_HUNTER");
    }

    @Test
    void buildAchievementsUnlocksDominantThiefOnlyWithEnoughGamesAndWinRate() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        5,
                        4,
                        180,
                        80.0,
                        4
                );

        assertAchievementUnlocked(achievements, "DOMINANT_THIEF");
    }

    @Test
    void buildAchievementsDoesNotUnlockDominantThiefWithHighWinRateButTooFewGames() {
        List<AchievementDTO> achievements =
                playerAchievementService.buildAchievements(
                        4,
                        4,
                        180,
                        100.0,
                        4
                );

        assertAchievementLocked(achievements, "DOMINANT_THIEF");
    }

    private void assertAchievementUnlocked(
            List<AchievementDTO> achievements,
            String code
    ) {
        assertThat(achievements)
                .filteredOn(achievement -> achievement.code().equals(code))
                .singleElement()
                .satisfies(achievement ->
                        assertThat(achievement.unlocked()).isTrue()
                );
    }

    private void assertAchievementLocked(
            List<AchievementDTO> achievements,
            String code
    ) {
        assertThat(achievements)
                .filteredOn(achievement -> achievement.code().equals(code))
                .singleElement()
                .satisfies(achievement ->
                        assertThat(achievement.unlocked()).isFalse()
                );
    }
}