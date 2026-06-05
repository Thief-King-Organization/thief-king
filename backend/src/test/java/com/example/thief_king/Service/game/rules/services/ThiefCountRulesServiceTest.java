package com.example.thief_king.service.game.rules.services;

import com.example.thief_king.service.game.rules.utils.TrickRulesHelper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ExtendWith(MockitoExtension.class)
class ThiefCountRulesServiceTest {

  @Mock
  private TrickRulesHelper trickHelper;

  @InjectMocks
  private ThiefCountRulesService service;

  // ─────────────────────────────────────────────
  // calculateRoundPoints — exact bet (100%)
  // ─────────────────────────────────────────────

  @ParameterizedTest
  @CsvSource({
      "1, 1, 1, 10",   // round 1, bet 1, won 1 → 1*10=10
      "3, 2, 2, 30",   // round 3, bet 2, won 2 → 3*10=30
      "5, 3, 3, 50",   // round 5, bet 3, won 3 → 5*10=50
      "10, 5, 5, 100"  // round 10, bet 5, won 5 → 10*10=100
  })
  void calculateRoundPoints_exactBet_returnsFullPotential(
      int roundNumber, int bet, int wonTricks, int expectedPoints) {
    assertEquals(expectedPoints, service.calculateRoundPoints(roundNumber, bet, wonTricks));
  }

  // ─────────────────────────────────────────────
  // calculateRoundPoints — off-by-1 (50%)
  // ─────────────────────────────────────────────

  @ParameterizedTest
  @CsvSource({
      "1, 1, 0, 5",    // round 1, bet 1, won 0 → 10/2=5
      "1, 1, 2, 5",    // round 1, bet 1, won 2 → 10/2=5
      "3, 2, 1, 15",   // round 3, bet 2, won 1 → 30/2=15
      "3, 2, 3, 15",   // round 3, bet 2, won 3 → 30/2=15
      "4, 3, 2, 20",   // round 4, bet 3, won 2 → 40/2=20
      "4, 3, 4, 20"    // round 4, bet 3, won 4 → 40/2=20
  })
  void calculateRoundPoints_offByOne_returnsHalfPotential(
      int roundNumber, int bet, int wonTricks, int expectedPoints) {
    assertEquals(expectedPoints, service.calculateRoundPoints(roundNumber, bet, wonTricks));
  }

  // ─────────────────────────────────────────────
  // calculateRoundPoints — off-by-2+ (0%)
  // ─────────────────────────────────────────────

  @ParameterizedTest
  @CsvSource({
      "3, 2, 0, 0",    // round 3, bet 2, won 0 → diff=2 → 0
      "3, 2, 4, 0",    // round 3, bet 2, won 4 → diff=2 → 0
      "5, 3, 0, 0",    // round 5, bet 3, won 0 → diff=3 → 0
      "5, 3, 6, 0"     // round 5, bet 3, won 6 → diff=3 → 0
  })
  void calculateRoundPoints_offByTwoOrMore_returnsZero(
      int roundNumber, int bet, int wonTricks, int expectedPoints) {
    assertEquals(expectedPoints, service.calculateRoundPoints(roundNumber, bet, wonTricks));
  }

  // ─────────────────────────────────────────────
  // calculateRoundPoints — bet=0 edge cases
  // ─────────────────────────────────────────────

  @Test
  void calculateRoundPoints_betZeroExact_returnsFullPotential() {
    // round 4, bet 0, won 0 → 4*10=40 (100%)
    assertEquals(40, service.calculateRoundPoints(4, 0, 0));
  }

  @Test
  void calculateRoundPoints_betZeroOffByOne_returnsHalfPotential() {
    // round 4, bet 0, won 1 → 40/2=20 (50%)
    assertEquals(20, service.calculateRoundPoints(4, 0, 1));
  }

  // ─────────────────────────────────────────────
  // getAccuracyMultiplier
  // ─────────────────────────────────────────────

  @ParameterizedTest
  @CsvSource({
      "3, 3, 1.0",     // exact → 1.0
      "0, 0, 1.0",     // bet=0 exact → 1.0
      "1, 0, 0.5",     // off-by-1 → 0.5
      "0, 1, 0.5",     // bet=0 off-by-1 → 0.5
      "5, 7, 0.0",     // off-by-2 → 0.0
      "7, 5, 0.0",     // off-by-2 → 0.0
      "0, 5, 0.0"      // off-by-5 → 0.0
  })
  void getAccuracyMultiplier_returnsCorrectMultiplier(
      int bet, int wonTricks, double expectedMultiplier) {
    assertEquals(expectedMultiplier, service.getAccuracyMultiplier(bet, wonTricks), 0.001);
  }
}
