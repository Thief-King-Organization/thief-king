package com.example.thief_king.service.game.result;

import com.example.thief_king.model.dto.game.GameHistoryDTO;
import com.example.thief_king.model.dto.game.PlayerResultDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.ScoringMethod;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GameResultMapperTest {

    private final GameResultMapper mapper = new GameResultMapper();

    private Player createPlayer(Integer id, String alias) {
        Player player = new Player();
        player.setId(id);
        player.setAlias(alias);
        return player;
    }

    private Game createGame(Long id, ScoringMethod scoringMethod) {
        Game game = new Game();
        game.setId(id);
        game.setScoringMethod(scoringMethod);
        return game;
    }

    private GameResult createGameResult(Game game, Player player,
                                          int score, int ranking, LocalDateTime endDate) {
        return GameResult.builder()
                .game(game)
                .player(player)
                .finalScore(score)
                .ranking(ranking)
                .endDate(endDate)
                .build();
    }

    @Test
    void toHistoryDTOsGroupsByGameId() {
        Game game1 = createGame(1L, ScoringMethod.CLASSIC);
        Game game2 = createGame(2L, ScoringMethod.CLASSIC);

        Player player1 = createPlayer(1, "Alice");
        Player player2 = createPlayer(2, "Bob");
        Player player3 = createPlayer(3, "Charlie");

        LocalDateTime now = LocalDateTime.now();

        List<GameResult> results = List.of(
                // Game 1: 3 players
                createGameResult(game1, player1, 100, 1, now),
                createGameResult(game1, player2, 80, 2, now),
                createGameResult(game1, player3, 60, 3, now),
                // Game 2: 3 players
                createGameResult(game2, player1, 90, 2, now.minusDays(1)),
                createGameResult(game2, player2, 110, 1, now.minusDays(1)),
                createGameResult(game2, player3, 70, 3, now.minusDays(1))
        );

        List<GameHistoryDTO> dtos = mapper.toHistoryDTOs(results);

        // Verify both game IDs are present in the grouping
        assertEquals(2, dtos.size(),
                "Should produce one DTO per game, got " + dtos.size() +
                ". Game IDs: " + results.stream().map(r -> r.getGame().getId()).toList());
    }

    @Test
    void toHistoryDTOsSortsByEndDateDescending() {
        Game game1 = createGame(1L, ScoringMethod.CLASSIC);
        Game game2 = createGame(2L, ScoringMethod.CLASSIC);
        Player player = createPlayer(1, "Player");

        LocalDateTime earlier = LocalDateTime.of(2024, 1, 1, 0, 0);
        LocalDateTime later = LocalDateTime.of(2024, 6, 15, 0, 0);

        List<GameResult> results = List.of(
                createGameResult(game2, player, 100, 1, earlier),
                createGameResult(game1, player, 100, 1, later)
        );

        List<GameHistoryDTO> dtos = mapper.toHistoryDTOs(results);

        assertEquals(2, dtos.size());
        assertEquals(1L, dtos.get(0).gameId());  // later endDate first
        assertEquals(2L, dtos.get(1).gameId());  // earlier endDate second
    }

    @Test
    void toHistoryDTOsMapsAllParticipants() {
        Game game = createGame(1L, ScoringMethod.CLASSIC);
        Player player1 = createPlayer(1, "Alice");
        Player player2 = createPlayer(2, "Bob");
        Player player3 = createPlayer(3, "Charlie");

        LocalDateTime now = LocalDateTime.now();

        List<GameResult> results = List.of(
                createGameResult(game, player1, 100, 1, now),
                createGameResult(game, player2, 80, 2, now),
                createGameResult(game, player3, 60, 3, now)
        );

        List<GameHistoryDTO> dtos = mapper.toHistoryDTOs(results);

        assertEquals(1, dtos.size());
        GameHistoryDTO dto = dtos.get(0);

        List<PlayerResultDTO> participants = dto.participants();
        assertEquals(3, participants.size());

        // Assert sorted by ranking
        assertEquals("Alice", participants.get(0).alias());
        assertEquals(1, participants.get(0).ranking());
        assertEquals(100, participants.get(0).finalScore());

        assertEquals("Bob", participants.get(1).alias());
        assertEquals(2, participants.get(1).ranking());
        assertEquals(80, participants.get(1).finalScore());

        assertEquals("Charlie", participants.get(2).alias());
        assertEquals(3, participants.get(2).ranking());
        assertEquals(60, participants.get(2).finalScore());
    }

    @Test
    void toHistoryDTOsPropagatesScoringMethod() {
        Game game = createGame(1L, ScoringMethod.CLASSIC);
        Player player = createPlayer(1, "Player");

        List<GameResult> results = List.of(
                createGameResult(game, player, 100, 1, LocalDateTime.now())
        );

        List<GameHistoryDTO> dtos = mapper.toHistoryDTOs(results);

        assertEquals(1, dtos.size());
        assertEquals("CLASSIC", dtos.get(0).scoringMethod());
    }

    @Test
    void toHistoryDTOsHandlesNullScoringMethodAsClassic() {
        Game game = createGame(1L, null);
        Player player = createPlayer(1, "Player");

        List<GameResult> results = List.of(
                createGameResult(game, player, 100, 1, LocalDateTime.now())
        );

        List<GameHistoryDTO> dtos = mapper.toHistoryDTOs(results);

        assertEquals(1, dtos.size());
        assertEquals("CLASSIC", dtos.get(0).scoringMethod());
    }

    @Test
    void toHistoryDTOsWithEmptyListReturnsEmptyList() {
        List<GameHistoryDTO> dtos = mapper.toHistoryDTOs(List.of());
        assertTrue(dtos.isEmpty());
    }

    @Test
    void toSingleGameHistoryDTOReturnsDtoForValidInput() {
        Game game = createGame(1L, ScoringMethod.CLASSIC);
        Player player = createPlayer(1, "Player");

        List<GameResult> results = List.of(
                createGameResult(game, player, 100, 1, LocalDateTime.now())
        );

        GameHistoryDTO dto = mapper.toSingleGameHistoryDTO(results);
        assertNotNull(dto);
        assertEquals(1L, dto.gameId());
    }

    @Test
    void toSingleGameHistoryDTOReturnsNullForNullInput() {
        assertNull(mapper.toSingleGameHistoryDTO(null));
    }

    @Test
    void toSingleGameHistoryDTOReturnsNullForEmptyInput() {
        assertNull(mapper.toSingleGameHistoryDTO(List.of()));
    }

    @Test
    void toSingleGameHistoryDTOHandlesMultipleResults() {
        Game game = createGame(1L, ScoringMethod.CLASSIC);
        Player player1 = createPlayer(1, "Alice");
        Player player2 = createPlayer(2, "Bob");

        List<GameResult> results = List.of(
                createGameResult(game, player1, 100, 1, LocalDateTime.now()),
                createGameResult(game, player2, 80, 2, LocalDateTime.now())
        );

        GameHistoryDTO dto = mapper.toSingleGameHistoryDTO(results);
        assertNotNull(dto);
        assertEquals(1L, dto.gameId());
        assertEquals(2, dto.participants().size());
    }
}
