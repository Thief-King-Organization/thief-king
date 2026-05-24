package com.example.thief_king.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;
import static org.mockito.BDDMockito.given;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.thief_king.model.dto.PlayerStatsDTO;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.PlayerRepository;
import com.example.thief_king.repository.PlayerStatsRepository;
import com.example.thief_king.service.player.stats.PlayerAchievementService;
import com.example.thief_king.service.player.stats.PlayerStatsService;



@ExtendWith(MockitoExtension.class)
class PlayerStatsServiceTest {

    private static final String EMAIL = "user1@gmail.com";
    private static final Integer PLAYER_ID = 1;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private PlayerStatsRepository playerStatsRepository;

    @Mock
    private PlayerAchievementService playerAchievementService;

    @InjectMocks
    private PlayerStatsService playerStatsService;

    private Player player;

    @BeforeEach
    void setUp() {
        player = new Player();
        player.setId(PLAYER_ID);
        player.setEmail(EMAIL);
        player.setAlias("user1");
    }

    @Test
    void getPlayerStatsReturnsEmptyStatsWhenPlayerHasNoFinishedGames() {
        given(playerRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(player));

        given(playerStatsRepository.countByPlayerId(PLAYER_ID))
                .willReturn(0);

        given(playerStatsRepository.countByPlayerIdAndRanking(PLAYER_ID, 1))
                .willReturn(0);

        given(playerStatsRepository.findTopByPlayerIdOrderByFinalScoreDesc(PLAYER_ID))
                .willReturn(Optional.empty());

        given(playerStatsRepository.findAverageScoreByPlayerId(PLAYER_ID))
                .willReturn(null);

        given(playerStatsRepository.countPodiumsByPlayerId(PLAYER_ID))
                .willReturn(0);

        given(playerAchievementService.buildAchievements(
                0,
                0,
                0,
                0.0,
                0
        )).willReturn(List.of());

        PlayerStatsDTO stats = playerStatsService.getStats(EMAIL);

        assertThat(stats.gamesPlayed()).isEqualTo(0);
        assertThat(stats.gamesWon()).isEqualTo(0);
        assertThat(stats.winRate()).isEqualTo(0.0);
        assertThat(stats.bestScore()).isEqualTo(0);
        assertThat(stats.averageScore()).isEqualTo(0.0);
        assertThat(stats.podiumsTotal()).isEqualTo(0);
        assertThat(stats.achievements()).isEmpty();
    }

    @Test
    void getPlayerStatsCalculatesStatsCorrectly() {
        GameResult bestResult = new GameResult();
        bestResult.setFinalScore(260);

        given(playerRepository.findByEmail(EMAIL))
                .willReturn(Optional.of(player));

        given(playerStatsRepository.countByPlayerId(PLAYER_ID))
                .willReturn(6);

        given(playerStatsRepository.countByPlayerIdAndRanking(PLAYER_ID, 1))
                .willReturn(2);

        given(playerStatsRepository.findTopByPlayerIdOrderByFinalScoreDesc(PLAYER_ID))
                .willReturn(Optional.of(bestResult));

        given(playerStatsRepository.findAverageScoreByPlayerId(PLAYER_ID))
                .willReturn(160.0);

        given(playerStatsRepository.countPodiumsByPlayerId(PLAYER_ID))
                .willReturn(4);

        given(playerAchievementService.buildAchievements(
                6,
                2,
                260,
                33.333333333333336,
                4
        )).willReturn(List.of());

        PlayerStatsDTO stats = playerStatsService.getStats(EMAIL);

        assertThat(stats.gamesPlayed()).isEqualTo(6);
        assertThat(stats.gamesWon()).isEqualTo(2);
        assertThat(stats.bestScore()).isEqualTo(260);
        assertThat(stats.averageScore()).isEqualTo(160.0);
        assertThat(stats.podiumsTotal()).isEqualTo(4);
        assertThat(stats.winRate()).isCloseTo(33.33, within(0.01));
        assertThat(stats.achievements()).isEmpty();
    }

    @Test
    void getPlayerStatsThrowsExceptionWhenPlayerDoesNotExist() {
        given(playerRepository.findByEmail("unknown@gmail.com"))
                .willReturn(Optional.empty());

        assertThatThrownBy(() -> playerStatsService.getStats("unknown@gmail.com"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("Jugador no encontrado");
    }
}