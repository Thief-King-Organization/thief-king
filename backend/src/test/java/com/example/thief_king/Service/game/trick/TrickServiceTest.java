package com.example.thief_king.service.game.trick;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.server.ResponseStatusException;

import com.example.thief_king.model.entity.partida.Card;
import com.example.thief_king.model.entity.partida.CardType;
import com.example.thief_king.model.entity.partida.Game;
import com.example.thief_king.model.entity.partida.GameState;
import com.example.thief_king.model.entity.partida.Play;
import com.example.thief_king.model.entity.partida.Round;
import com.example.thief_king.model.entity.partida.Trick;
import com.example.thief_king.model.enums.CardCategory;
import com.example.thief_king.model.enums.ScoringMethod;
import com.example.thief_king.service.game.GameEventPublisher;
import com.example.thief_king.service.game.GameStateManager;
import com.example.thief_king.service.game.ranking.RankingService;
import com.example.thief_king.service.game.round.RoundService;
import com.example.thief_king.service.game.rules.interfaces.GameRulesInterface;
import com.example.thief_king.service.game.rules.utils.CardRulesHelper;
import com.example.thief_king.service.game.score.ScoreService;

class TrickServiceTest {

    @Mock
    private ScoreService scoreService;

    @Mock
    private GameEventPublisher gameEventPublisher;

    @Mock
    private RoundService roundService;

    @Mock
    private TaskScheduler taskScheduler;

    @Mock
    private CardRulesHelper cardRulesHelper;

    @Mock
    private GameRulesInterface classicRules;

    @Mock
    private RankingService rankingService;

    @Mock
    private GameStateManager gameStateManager;

    private TrickService trickService;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);

        Map<String, GameRulesInterface> strategies = new HashMap<>();
        strategies.put("classicRules", classicRules);

        trickService = new TrickService(
            scoreService,
            gameEventPublisher,
            strategies,
            roundService,
            taskScheduler,
            cardRulesHelper,
            rankingService,
            gameStateManager
        );
    }

    @Test
    void shouldReturnCurrentTrickWhenRoundHasActiveTrick() {
        Trick trick = Trick.builder()
            .turn(1)
            .build();

        Round round = Round.builder()
            .currentTrick(trick)
            .build();

        Trick result = trickService.getCurrentTrick(round);

        assertThat(result).isEqualTo(trick);
    }

    @Test
    void shouldThrowExceptionWhenRoundHasNoCurrentTrick() {
        Round round = Round.builder()
            .currentTrick(null)
            .build();

        assertThatThrownBy(() -> trickService.getCurrentTrick(round))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("La ronda no tiene una baza activa");
    }

    @Test
    void shouldValidatePlayerHasNotPlayedInCurrentTrick() {
        Trick trick = Trick.builder()
            .plays(List.of(
                play(0, numberCard(), 0),
                play(1, numberCard(), 1)
            ))
            .build();

        trickService.validatePlayerHasNotPlayedInCurrentTrick(trick, 2);
    }

    @Test
    void shouldThrowExceptionWhenPlayerAlreadyPlayedInCurrentTrick() {
        Trick trick = Trick.builder()
            .plays(List.of(
                play(0, numberCard(), 0),
                play(1, numberCard(), 1)
            ))
            .build();

        assertThatThrownBy(() -> trickService.validatePlayerHasNotPlayedInCurrentTrick(trick, 1))
            .isInstanceOf(ResponseStatusException.class)
            .hasMessageContaining("El jugador ya ha jugado una carta en esta baza");
    }

    @Test
    void shouldReturnTrueWhenTrickIsComplete() {
        Trick trick = Trick.builder()
            .plays(List.of(
                play(0, numberCard(), 0),
                play(1, numberCard(), 1),
                play(2, numberCard(), 2)
            ))
            .build();

        GameState gameState = GameState.builder()
            .players(Arrays.asList(null, null, null))
            .build();

        boolean result = trickService.isTrickComplete(trick, gameState);

        assertThat(result).isTrue();
    }

    @Test
    void shouldReturnFalseWhenTrickIsNotComplete() {
        Trick trick = Trick.builder()
            .plays(List.of(
                play(0, numberCard(), 0)
            ))
            .build();

        GameState gameState = GameState.builder()
            .players(Arrays.asList(null, null, null))
            .build();

        boolean result = trickService.isTrickComplete(trick, gameState);

        assertThat(result).isFalse();
    }

    @Test
    void shouldIncrementTricksWonWhenMapAlreadyExists() {
        Round round = Round.builder()
            .wonTricks(new HashMap<>(Map.of(1, 2)))
            .build();

        trickService.incrementTricksWon(round, 1);

        assertThat(round.getWonTricks().get(1)).isEqualTo(3);
    }

    @Test
    void shouldInitializeWonTricksMapWhenIncrementingFirstTrick() {
        Round round = Round.builder()
            .wonTricks(null)
            .build();

        trickService.incrementTricksWon(round, 2);

        assertThat(round.getWonTricks()).containsEntry(2, 1);
    }

    @Test
    void shouldAddCompletedTrickWhenListAlreadyExists() {
        Trick trick = Trick.builder()
            .turn(1)
            .build();

        Round round = Round.builder()
            .completedTricks(new ArrayList<>())
            .build();

        trickService.addCompletedTrick(round, trick);

        assertThat(round.getCompletedTricks()).containsExactly(trick);
    }

    @Test
    void shouldInitializeCompletedTricksListWhenAddingCompletedTrick() {
        Trick trick = Trick.builder()
            .turn(1)
            .build();

        Round round = Round.builder()
            .completedTricks(null)
            .build();

        trickService.addCompletedTrick(round, trick);

        assertThat(round.getCompletedTricks()).containsExactly(trick);
    }

    @Test
    void shouldCloseTrickIncrementWinnerAndScheduleNextTrickWhenThereIsWinner() {
        Long gameId = 1L;

        Game game = Game.builder()
            .scoringMethod(ScoringMethod.CLASSIC)
            .build();

        GameState gameState = GameState.builder()
            .players(Arrays.asList(null, null, null))
            .build();

        Round round = Round.builder()
            .roundNumber(2)
            .leader(0)
            .turn(0)
            .wonTricks(new HashMap<>())
            .completedTricks(new ArrayList<>())
            .build();

        Play winnerPlay = play(2, numberCard(), 2);

        Trick trick = Trick.builder()
            .leader(0)
            .turn(1)
            .isClosed(false)
            .plays(List.of(
                play(0, numberCard(), 0),
                play(1, numberCard(), 1),
                winnerPlay
            ))
            .build();

        given(classicRules.determineTrickWinner(trick)).willReturn(winnerPlay);

        trickService.finishTrick(round, trick, gameState, gameId, game);

        assertThat(trick.getIsClosed()).isTrue();
        assertThat(round.getCompletedTricks()).contains(trick);
        assertThat(round.getWonTricks()).containsEntry(2, 1);
        assertThat(round.getLeader()).isEqualTo(2);
        assertThat(round.getTurn()).isNull();

        verify(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
        verify(gameEventPublisher, never()).roundScore(any(), any());
    }

    @Test
    void shouldPublishRoundScoreAndNotScheduleNextTrickWhenLastTrickOfRound() {
        Long gameId = 1L;

        Game game = Game.builder()
            .scoringMethod(ScoringMethod.CLASSIC)
            .build();

        GameState gameState = GameState.builder()
            .players(Arrays.asList(null, null))
            .build();

        Round round = Round.builder()
            .roundNumber(1)
            .leader(0)
            .turn(0)
            .wonTricks(new HashMap<>())
            .completedTricks(new ArrayList<>())
            .build();

        Play winnerPlay = play(0, numberCard(), 0);

        Trick trick = Trick.builder()
            .leader(0)
            .turn(1)
            .isClosed(false)
            .plays(List.of(
                winnerPlay,
                play(1, numberCard(), 1)
            ))
            .build();

        given(classicRules.determineTrickWinner(trick)).willReturn(winnerPlay);
        given(scoreService.calculateAllPlayersRoundPoints(gameState, game, round))
            .willReturn(List.of());

        trickService.finishTrick(round, trick, gameState, gameId, game);

        assertThat(trick.getIsClosed()).isTrue();
        assertThat(round.getCompletedTricks()).contains(trick);
        assertThat(round.getWonTricks()).containsEntry(0, 1);

        verify(gameEventPublisher).roundScore(eq(gameId), eq(List.of()));
        verify(roundService).scheduleAutomaticAdvanceToNextRound(gameId, round.getRoundNumber());
        verify(taskScheduler, never()).schedule(any(Runnable.class), any(Instant.class));
    }

    @Test
    void shouldSetWhiteGlovePlayerAsNextLeaderWhenTrickIsCancelled() {
        Long gameId = 1L;

        Game game = Game.builder()
            .scoringMethod(ScoringMethod.CLASSIC)
            .build();

        GameState gameState = GameState.builder()
            .players(Arrays.asList(null, null, null))
            .build();

        Round round = Round.builder()
            .roundNumber(2)
            .leader(0)
            .turn(0)
            .wonTricks(new HashMap<>())
            .completedTricks(new ArrayList<>())
            .build();

        Card thief = thiefCard();
        Card whiteGlove = whiteGloveCard();
        Card blackWidow = blackWidowCard();

        Trick trick = Trick.builder()
            .leader(0)
            .turn(1)
            .isClosed(false)
            .plays(List.of(
                play(0, thief, 0),
                play(1, whiteGlove, 1),
                play(2, blackWidow, 2)
            ))
            .build();

        given(classicRules.determineTrickWinner(trick)).willReturn(null);

        given(cardRulesHelper.isWhiteGlove(thief)).willReturn(false);
        given(cardRulesHelper.isPolice(thief)).willReturn(false);

        given(cardRulesHelper.isWhiteGlove(whiteGlove)).willReturn(true);
        given(cardRulesHelper.isPolice(whiteGlove)).willReturn(false);

        given(cardRulesHelper.isWhiteGlove(blackWidow)).willReturn(false);
        given(cardRulesHelper.isPolice(blackWidow)).willReturn(false);

        trickService.finishTrick(round, trick, gameState, gameId, game);

        assertThat(trick.getIsClosed()).isTrue();
        assertThat(round.getCompletedTricks()).contains(trick);
        assertThat(round.getWonTricks()).isEmpty();
        assertThat(round.getLeader()).isEqualTo(1);
        assertThat(round.getTurn()).isNull();

        verify(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
        verify(gameEventPublisher, never()).roundScore(any(), any());
    }

    @Test
    void shouldSetTheoreticalWinnerAsNextLeaderWhenPoliceCancelsTrick() {
        Long gameId = 1L;

        Game game = Game.builder()
            .scoringMethod(ScoringMethod.CLASSIC)
            .build();

        GameState gameState = GameState.builder()
            .players(Arrays.asList(null, null, null, null))
            .build();

        Round round = Round.builder()
            .roundNumber(2)
            .leader(0)
            .turn(0)
            .wonTricks(new HashMap<>())
            .completedTricks(new ArrayList<>())
            .build();

        Card numberOne = numberCard();
        Card numberTwo = numberCard();
        Card thiefKing = thiefKingCard();
        Card police = policeCard();

        Play theoreticalWinner = play(2, thiefKing, 2);

        Trick trick = Trick.builder()
            .leader(0)
            .turn(1)
            .isClosed(false)
            .plays(List.of(
                play(0, numberOne, 0),
                play(1, numberTwo, 1),
                theoreticalWinner,
                play(3, police, 3)
            ))
            .build();

        given(classicRules.determineTrickWinner(trick)).willReturn(null);

        given(cardRulesHelper.isWhiteGlove(numberOne)).willReturn(false);
        given(cardRulesHelper.isPolice(numberOne)).willReturn(false);

        given(cardRulesHelper.isWhiteGlove(numberTwo)).willReturn(false);
        given(cardRulesHelper.isPolice(numberTwo)).willReturn(false);

        given(cardRulesHelper.isWhiteGlove(thiefKing)).willReturn(false);
        given(cardRulesHelper.isPolice(thiefKing)).willReturn(false);

        given(cardRulesHelper.isWhiteGlove(police)).willReturn(false);
        given(cardRulesHelper.isPolice(police)).willReturn(true);

        given(classicRules.determineTrickWinnerIgnoringPolice(trick))
            .willReturn(theoreticalWinner);

        trickService.finishTrick(round, trick, gameState, gameId, game);

        assertThat(trick.getIsClosed()).isTrue();
        assertThat(round.getCompletedTricks()).contains(trick);
        assertThat(round.getWonTricks()).isEmpty();
        assertThat(round.getLeader()).isEqualTo(2);
        assertThat(round.getTurn()).isNull();

        verify(taskScheduler).schedule(any(Runnable.class), any(Instant.class));
        verify(gameEventPublisher, never()).roundScore(any(), any());
    }

    private Play play(Integer playerIndex, Card card, Integer order) {
        return Play.builder()
            .playerIndex(playerIndex)
            .playedCard(card)
            .order(order)
            .build();
    }

    private Card numberCard() {
        CardType cardType = CardType.builder()
            .id("AMARILLO_10")
            .category(CardCategory.NUMERO)
            .number(10)
            .build();

        return Card.builder()
            .cardType(cardType)
            .build();
    }

    private Card whiteGloveCard() {
        return specialCard("GUANTE_BLANCO", CardCategory.GUANTE_BLANCO);
    }

    private Card thiefCard() {
        return specialCard("LADRON", CardCategory.LADRON);
    }

    private Card blackWidowCard() {
        return specialCard("VIUDA_NEGRA", CardCategory.VIUDA_NEGRA);
    }

    private Card specialCard(String id, CardCategory category) {
        CardType cardType = CardType.builder()
            .id(id)
            .category(category)
            .build();

        return Card.builder()
            .cardType(cardType)
            .build();
    }

    private Card policeCard() {
      return specialCard("POLICIA", CardCategory.POLICIA);
    }

    private Card thiefKingCard() {
      return specialCard("REY_LADRON", CardCategory.REY_LADRON);
    }
}