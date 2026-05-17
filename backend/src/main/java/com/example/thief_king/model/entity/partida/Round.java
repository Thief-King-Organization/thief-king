package com.example.thief_king.model.entity.partida;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.example.thief_king.model.entity.records.PlayerOnGame;
import com.example.thief_king.model.enums.RoundPhase;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Round {
  private Integer roundNumber;
  private RoundPhase roundPhase;
  private Integer leader;
  private Integer turn;
  private Map<Integer, Integer> bets;
  private Trick currentTrick;
  private List<Trick> completedTricks;
  private List<Hand> hands;
  private List<RoundResult> results;
  private Map<Integer, Integer> wonTricks;

  @Builder.Default
  private Set<Integer> summaryAcknowledgements = new HashSet<>();
}
