package com.example.thief_king.service.game.result;

import com.example.thief_king.model.dto.game.GameHistoryDTO;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameResult;
import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.repository.GameResultRepository;
import com.example.thief_king.repository.PlayerRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class GameResultServiceTest {

    @Mock
    private GameResultRepository gameResultRepository;

    @Mock
    private PlayerRepository playerRepository;

    @Mock
    private GameResultMapper gameResultMapper;

    @InjectMocks
    private GameResultService gameResultService;

    @Captor
    private ArgumentCaptor<List<GameResult>> resultsCaptor;

    private static final String EMAIL = "player@test.com";

    private static final Integer PLAYER_ID = 1;

    private static final LocalDateTime FROM =
            LocalDateTime.of(2024, 1, 1, 0, 0);

    private static final LocalDateTime TO =
            LocalDateTime.of(2024, 12, 31, 23, 59);

    private Player createPlayer() {

        Player player = new Player();

        player.setId(PLAYER_ID);
        player.setEmail(EMAIL);
        player.setAlias("TestPlayer");

        return player;
    }

    private Game createGame(Long id) {

        Game game = new Game();

        game.setId(id);

        return game;
    }

    private GameResult createGameResult(
            Game game,
            Player player,
            int score,
            int ranking,
            LocalDateTime endDate
    ) {

        return GameResult.builder()
                .game(game)
                .player(player)
                .finalScore(score)
                .ranking(ranking)
                .endDate(endDate)
                .build();
    }

    @Test
    void getHistoryWithNoFiltersReturnsAllResults() {

        Player player = createPlayer();

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(player));

        List<GameResult> results = List.of();

        when(gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(PLAYER_ID))
                .thenReturn(results);

        List<GameHistoryDTO> actual =
                gameResultService.getHistory(
                        EMAIL,
                        null,
                        null,
                        null
                );

        assertNotNull(actual);
        assertTrue(actual.isEmpty());

        verify(playerRepository)
                .findByEmail(EMAIL);

        verify(gameResultRepository)
                .findByPlayerIdOrderByEndDateDesc(PLAYER_ID);

        verifyNoInteractions(gameResultMapper);
    }

    @Test
    void getHistoryWithDateFilterUsesBetweenQuery() {

        Player player = createPlayer();

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(player));

        List<GameResult> results = List.of();

        when(gameResultRepository
                .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                        PLAYER_ID,
                        FROM,
                        TO
                ))
                .thenReturn(results);

        List<GameHistoryDTO> actual =
                gameResultService.getHistory(
                        EMAIL,
                        FROM,
                        TO,
                        null
                );

        assertNotNull(actual);
        assertTrue(actual.isEmpty());

        verify(gameResultRepository)
                .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                        PLAYER_ID,
                        FROM,
                        TO
                );

        verifyNoInteractions(gameResultMapper);
    }

    @Test
    void getHistoryFiltersByAlias() {

        Player player = createPlayer();

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(player));

        Game game1 = createGame(1L);
        Game game2 = createGame(2L);

        Player otherPlayer = new Player();

        otherPlayer.setId(99);
        otherPlayer.setAlias("OtherAlias");

        GameResult r1 =
                createGameResult(
                        game1,
                        player,
                        100,
                        1,
                        LocalDateTime.now()
                );

        GameResult r2 =
                createGameResult(
                        game2,
                        otherPlayer,
                        90,
                        2,
                        LocalDateTime.now()
                );

        List<GameResult> allResults = List.of(r1, r2);

        when(gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(PLAYER_ID))
                .thenReturn(allResults);

        List<GameHistoryDTO> expectedDtos =
                List.of(mock(GameHistoryDTO.class));

        when(gameResultMapper
                .toHistoryDTOs(anyList(), eq(PLAYER_ID)))
                .thenReturn(expectedDtos);

        List<GameHistoryDTO> actual =
                gameResultService.getHistory(
                        EMAIL,
                        null,
                        null,
                        "TestPlayer"
                );

        assertSame(expectedDtos, actual);

        verify(gameResultMapper)
                .toHistoryDTOs(anyList(), eq(PLAYER_ID));
    }

    @Test
    void getHistoryAliasFilterIsCaseInsensitive() {

        Player player = createPlayer();

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(player));

        Game game1 = createGame(1L);

        GameResult r1 =
                createGameResult(
                        game1,
                        player,
                        100,
                        1,
                        LocalDateTime.now()
                );

        List<GameResult> allResults = List.of(r1);

        when(gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(PLAYER_ID))
                .thenReturn(allResults);

        List<GameHistoryDTO> expectedDtos =
                List.of(mock(GameHistoryDTO.class));

        when(gameResultMapper
                .toHistoryDTOs(anyList(), eq(PLAYER_ID)))
                .thenReturn(expectedDtos);

        List<GameHistoryDTO> actual =
                gameResultService.getHistory(
                        EMAIL,
                        null,
                        null,
                        "testplayer"
                );

        assertSame(expectedDtos, actual);
    }

    @Test
    void getHistoryAliasFilterDoesNotMatchDifferentAlias() {

        Player player = createPlayer();

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(player));

        Game game1 = createGame(1L);

        GameResult r1 =
                createGameResult(
                        game1,
                        player,
                        100,
                        1,
                        LocalDateTime.now()
                );

        List<GameResult> allResults = List.of(r1);

        when(gameResultRepository
                .findByPlayerIdOrderByEndDateDesc(PLAYER_ID))
                .thenReturn(allResults);

        List<GameHistoryDTO> expectedDtos = List.of();

        when(gameResultMapper
                .toHistoryDTOs(anyList(), eq(PLAYER_ID)))
                .thenReturn(expectedDtos);

        List<GameHistoryDTO> actual =
                gameResultService.getHistory(
                        EMAIL,
                        null,
                        null,
                        "Other"
                );

        assertSame(expectedDtos, actual);
    }

    @Test
    void getHistoryWithCombinedDateAndAliasFilters() {

        Player player = createPlayer();

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.of(player));

        Game game1 = createGame(1L);

        GameResult r1 =
                createGameResult(
                        game1,
                        player,
                        100,
                        1,
                        FROM.plusDays(1)
                );

        List<GameResult> dateFiltered = List.of(r1);

        when(gameResultRepository
                .findByPlayerIdAndEndDateBetweenOrderByEndDateDesc(
                        PLAYER_ID,
                        FROM,
                        TO
                ))
                .thenReturn(dateFiltered);

        List<GameHistoryDTO> expectedDtos =
                List.of(mock(GameHistoryDTO.class));

        when(gameResultMapper
                .toHistoryDTOs(anyList(), eq(PLAYER_ID)))
                .thenReturn(expectedDtos);

        List<GameHistoryDTO> actual =
                gameResultService.getHistory(
                        EMAIL,
                        FROM,
                        TO,
                        "TestPlayer"
                );

        assertSame(expectedDtos, actual);
    }

    @Test
    void getHistoryThrowsWhenPlayerNotFound() {

        when(playerRepository.findByEmail(EMAIL))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalArgumentException.class,
                () -> gameResultService.getHistory(
                        EMAIL,
                        null,
                        null,
                        null
                )
        );
    }

    @Test
    void persistResultsSortsByScoreDescAndAssignsRanking() {

        Player player = createPlayer();

        when(playerRepository.findById(1))
                .thenReturn(Optional.of(player));

        when(playerRepository.findById(2))
                .thenReturn(Optional.of(player));

        when(playerRepository.findById(3))
                .thenReturn(Optional.of(player));

        Game game = createGame(1L);

        List<PlayerOnGame> players = List.of(
                new PlayerOnGame(1, "Alice", 150),
                new PlayerOnGame(2, "Bob", 200),
                new PlayerOnGame(3, "Charlie", 100)
        );

        gameResultService.persistResults(game, players, Set.of());

        verify(gameResultRepository)
                .saveAll(resultsCaptor.capture());

        List<GameResult> saved =
                resultsCaptor.getValue();

        assertEquals(3, saved.size());

        assertEquals(1, saved.get(0).getRanking());
        assertEquals(200, saved.get(0).getFinalScore());

        assertEquals(2, saved.get(1).getRanking());
        assertEquals(150, saved.get(1).getFinalScore());

        assertEquals(3, saved.get(2).getRanking());
        assertEquals(100, saved.get(2).getFinalScore());
    }

    @Test
    void persistResultsDeletesExistingResultsBeforeInsert() {
        Player player = createPlayer();
        when(playerRepository.findById(1)).thenReturn(Optional.of(player));

        Game game = createGame(1L);
        List<PlayerOnGame> players = List.of(
                new PlayerOnGame(1, "Alice", 150));

        gameResultService.persistResults(game, players, Set.of());

        // Must delete existing rows before inserting
        verify(gameResultRepository).deleteByGameId(game.getId());
        // Must flush after delete so saveAll doesn't see stale data
        verify(gameResultRepository).flush();
        // Must still save the new results
        verify(gameResultRepository).saveAll(anyList());
    }

    @Test
    void persistResultsThrowsWhenPlayerNotFound() {

        when(playerRepository.findById(99))
                .thenReturn(Optional.empty());

        Game game = createGame(1L);

        List<PlayerOnGame> players = List.of(
                new PlayerOnGame(99, "Ghost", 0)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> gameResultService.persistResults(game, players, Set.of())
        );
    }
}