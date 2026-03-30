package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.lobby.Participation;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoundResult {
  private Integer wonTricks;
  private Integer wonPoints;
  private Integer bonus;

  private Participation participation;
}
