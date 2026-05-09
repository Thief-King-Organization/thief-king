package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.lobby.Participation;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoundResult {
  private String alias;
  private Integer bet;
  private Integer wonTricks;
  private Integer wonPoints;
  private Integer bonus;
  private Integer roundPoints;
  private Integer accumulatedScore;

  private Participation participation;
}
