package com.example.thief_king.model.entity.partida;

import java.util.List;
import java.util.Map;

import com.example.thief_king.model.enums.roundPhase;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Round {
  private Integer roundNumber;
  private roundPhase roundPhase;
  private Integer leader;
  private Integer turn;
  private Map<Integer, Integer> bets;
  private Trick currentTrick;
  private List<Hand> hands;
  private List<RoundResult> results;
  private Map<Integer, Integer> wonTricks;
}
