package com.example.thief_king.repository;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.lobby.ParticipationId;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.ScoringMethod;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
class GameResultRepositoryTest {

    @Autowired
    private GameResultRepository gameResultRepository;

    @Autowired
    private TestEntityManager em;

    private Player testPlayer;
    private Game testGame;
    private GameResult result1;
    private GameResult result2;
    private GameResult result3;

    @BeforeEach
    void setUp() {
        testPlayer = new Player();
        testPlayer.setNombre("Test");
        testPlayer.setApellidos("User");
        testPlayer.setEmail("test@example.com");
        testPlayer.setPassword("pass");
        testPlayer.setAlias("TestPlayer");
        em.persistAndFlush(testPlayer);

        Player otherPlayer = new Player();
        otherPlayer.setNombre("Other");
        otherPlayer.setApellidos("User");
        otherPlayer.setEmail("other@example.com");
        otherPlayer.setPassword("pass");
        otherPlayer.setAlias("OtherPlayer");
        em.persistAndFlush(otherPlayer);

        testGame = Game.builder()
                .codigo("TEST01")
                .esPrivada(false)
                .maxJugadores(4)
                .estado(GameStateEnum.FINALIZADA)
                .scoringMethod(ScoringMethod.CLASSIC)
                .fechaCreacion(LocalDateTime.of(2024, 6, 1, 10, 0))
                .endDate(LocalDateTime.of(2024, 6, 1, 11, 0))
                .build();
        em.persistAndFlush(testGame);

        // Create participations for the game
        Participation p1 = Participation.builder()
                .id(new ParticipationId(testPlayer.getId(), testGame.getId()))
                .player(testPlayer)
                .game(testGame)
                .isHost(true)
                .build();
        em.persistAndFlush(p1);

        Participation p2 = Participation.builder()
                .id(new ParticipationId(otherPlayer.getId(), testGame.getId()))
                .player(otherPlayer)
                .game(testGame)
                .isHost(false)
                .build();
        em.persistAndFlush(p2);

        Game secondGame = Game.builder()
                .codigo("TEST02")
                .esPrivada(false)
                .maxJugadores(4)
                .estado(GameStateEnum.FINALIZADA)
                .scoringMethod(ScoringMethod.CLASSIC)
                .fechaCreacion(LocalDateTime.of(2024, 7, 1, 10, 0))
                .endDate(LocalDateTime.of(2024, 7, 1, 11, 0))
                .build();
        em.persistAndFlush(secondGame);

        LocalDateTime now = LocalDateTime.now();

        result1 = GameResult.builder()
                .game(testGame)
                .player(testPlayer)
                .finalScore(100)
                .ranking(1)
                .endDate(now.minusDays(5))
                .build();
        em.persistAndFlush(result1);

        result2 = GameResult.builder()
                .game(testGame)
                .player(otherPlayer)
                .finalScore(80)
                .ranking(2)
                .endDate(now.minusDays(5))
                .build();
        em.persistAndFlush(result2);

        result3 = GameResult.builder()
                .game(secondGame)
                .player(testPlayer)
                .finalScore(90)
                .ranking(1)
                .endDate(now.minusDays(1))
                .build();
        em.persistAndFlush(result3);

        em.clear(); // Clear persistence context to force actual DB queries
    }

    @Test
    void findByPlayerIdOrderByEndDateDescReturnsResultsSortedByDate() {
        List<GameResult> results = gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(testPlayer.getId());

        assertEquals(2, results.size());
        assertTrue(results.get(0).getEndDate().isAfter(results.get(1).getEndDate())
                || results.get(0).getEndDate().isEqual(results.get(1).getEndDate()));
    }

    @Test
    void findByPlayerIdOrderByEndDateDescOnlyReturnsPlayerResults() {
        List<GameResult> results = gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(testPlayer.getId());

        assertEquals(2, results.size());
        for (GameResult r : results) {
            assertEquals(testPlayer.getId(), r.getPlayer().getId());
        }
    }

    @Test
    void findByPlayerIdOrderByEndDateDescEagerlyLoadsGame() {
        List<GameResult> results = gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(testPlayer.getId());

        assertFalse(results.isEmpty());
        // Game should be eagerly loaded (not a proxy)
        assertNotNull(results.get(0).getGame());
        assertNotNull(results.get(0).getGame().getId());
        assertEquals("TEST01", results.get(0).getGame().getCodigo());
    }

    @Test
    void findByPlayerIdOrderByEndDateDescEagerlyLoadsParticipations() {
        List<GameResult> results = gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(testPlayer.getId());

        assertFalse(results.isEmpty());
        // Participations should be eagerly loaded (not a proxy)
        assertNotNull(results.get(0).getGame().getParticipations());
        assertFalse(results.get(0).getGame().getParticipations().isEmpty());
    }

    @Test
    void findByPlayerIdAndEndDateBetweenOrderByEndDateDescFiltersByDate() {
        LocalDateTime from = LocalDateTime.now().minusDays(10);
        LocalDateTime to = LocalDateTime.now().minusDays(2);

        List<GameResult> results = gameResultRepository
                .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                        testPlayer.getId(), from, to);

        assertEquals(1, results.size());
        assertEquals(result1.getId(), results.get(0).getId());
    }

    @Test
    void findByPlayerIdAndEndDateBetweenOrderByEndDateDescReturnsEmptyForNoMatch() {
        LocalDateTime from = LocalDateTime.now().minusYears(5);
        LocalDateTime to = LocalDateTime.now().minusYears(4);

        List<GameResult> results = gameResultRepository
                .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                        testPlayer.getId(), from, to);

        assertTrue(results.isEmpty());
    }

    @Test
    void findByPlayerIdAndEndDateBetweenOrderByEndDateDescEagerlyLoadsAssociations() {
        LocalDateTime from = LocalDateTime.now().minusDays(10);
        LocalDateTime to = LocalDateTime.now().minusDays(2);

        List<GameResult> results = gameResultRepository
                .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                        testPlayer.getId(), from, to);

        assertEquals(1, results.size());
        GameResult result = results.get(0);

        // Game eagerly loaded
        assertNotNull(result.getGame());
        assertNotNull(result.getGame().getCodigo());

        // Participations eagerly loaded
        assertNotNull(result.getGame().getParticipations());
        assertFalse(result.getGame().getParticipations().isEmpty());
    }
}
