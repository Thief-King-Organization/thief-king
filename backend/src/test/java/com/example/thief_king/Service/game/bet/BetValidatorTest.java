package com.example.thief_king.service.game.bet;

import com.example.thief_king.model.entity.partida.Round;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BetValidatorTest {

  private BetValidator betValidator;

  @BeforeEach
  void setUp() {
    betValidator = new BetValidator();
  }

  // ─────────────────────────────────────────────
  // areAllBetsDone
  // ─────────────────────────────────────────────

  @Test
  void areAllBetsDoneReturnsFalseWhenBetsIsNull() {
    Round round = Round.builder().roundNumber(1).build();
    assertFalse(betValidator.areAllBetsDone(round, 3, Set.of()));
  }

  @Test
  void areAllBetsDoneReturnsFalseWhenNotAllPlayersBet() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertFalse(betValidator.areAllBetsDone(round, 3, Set.of()));
  }

  @Test
  void areAllBetsDoneReturnsTrueWhenAllActivePlayersBet() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 1);
    bets.put(2, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertTrue(betValidator.areAllBetsDone(round, 3, Set.of()));
  }

  @Test
  void areAllBetsDoneCountsExcludesInactivePlayers() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertTrue(betValidator.areAllBetsDone(round, 4, Set.of(2, 3)));
  }

  // ─────────────────────────────────────────────
  // getNextPlayerWithoutBet
  // ─────────────────────────────────────────────

  @Test
  void getNextPlayerWithoutBetReturnsNextInOrder() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertEquals(Integer.valueOf(1), betValidator.getNextPlayerWithoutBet(round, 3, 0, Set.of()));
  }

  @Test
  void getNextPlayerWithoutBetSkipsPlayersWhoAlreadyBet() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertEquals(Integer.valueOf(2), betValidator.getNextPlayerWithoutBet(round, 3, 1, Set.of()));
  }

  @Test
  void getNextPlayerWithoutBetSkipsInactivePlayers() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertEquals(Integer.valueOf(2), betValidator.getNextPlayerWithoutBet(round, 3, 0, Set.of(1)));
  }

  @Test
  void getNextPlayerWithoutBetReturnsNullWhenAllBet() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 1);
    bets.put(2, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertNull(betValidator.getNextPlayerWithoutBet(round, 3, 0, Set.of()));
  }

  @Test
  void getNextPlayerWithoutBetReturnsNullWhenOnlyInactiveRemain() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    Round round = Round.builder().roundNumber(1).bets(bets).build();
    assertNull(betValidator.getNextPlayerWithoutBet(round, 3, 0, Set.of(1, 2)));
  }

  // ─────────────────────────────────────────────
  // isLastPlayerToBet
  // ─────────────────────────────────────────────

  @Test
  void isLastPlayerToBetReturnsFalseWhenBetsIsNull() {
    Round round = Round.builder().roundNumber(2).build();
    assertFalse(betValidator.isLastPlayerToBet(round, 3, Set.of()));
  }

  @Test
  void isLastPlayerToBetReturnsFalseWhenNotLast() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    Round round = Round.builder().roundNumber(2).bets(bets).build();
    assertFalse(betValidator.isLastPlayerToBet(round, 3, Set.of()));
  }

  @Test
  void isLastPlayerToBetReturnsTrueWhenOnlyOneActivePlayerNeeded() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 1);
    Round round = Round.builder().roundNumber(2).bets(bets).build();
    assertTrue(betValidator.isLastPlayerToBet(round, 3, Set.of()));
  }

  @Test
  void isLastPlayerToBetAccountsForInactivePlayers() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    Round round = Round.builder().roundNumber(2).bets(bets).build();
    assertTrue(betValidator.isLastPlayerToBet(round, 4, Set.of(2, 3)));
  }

  // ─────────────────────────────────────────────
  // getPreviousBetsTotal
  // ─────────────────────────────────────────────

  @Test
  void getPreviousBetsTotalReturnsZeroWhenBetsNull() {
    Round round = Round.builder().roundNumber(2).build();
    assertEquals(0, betValidator.getPreviousBetsTotal(round));
  }

  @Test
  void getPreviousBetsTotalReturnsZeroWhenBetsEmpty() {
    Round round = Round.builder().roundNumber(2).bets(new HashMap<>()).build();
    assertEquals(0, betValidator.getPreviousBetsTotal(round));
  }

  @Test
  void getPreviousBetsTotalSumsAllBets() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 1);
    bets.put(1, 2);
    bets.put(2, 3);
    Round round = Round.builder().roundNumber(3).bets(bets).build();
    assertEquals(6, betValidator.getPreviousBetsTotal(round));
  }

  @Test
  void getPreviousBetsTotalSumsCorrectlyWithSingleBet() {
    Map<Integer, Integer> bets = new HashMap<>();
    bets.put(0, 5);
    Round round = Round.builder().roundNumber(3).bets(bets).build();
    assertEquals(5, betValidator.getPreviousBetsTotal(round));
  }
}
