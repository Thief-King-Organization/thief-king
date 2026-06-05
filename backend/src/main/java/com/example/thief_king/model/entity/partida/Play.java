package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.enums.GataLadronaMode;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Play {
  private Integer order;
  private Card playedCard;
  private Integer playerIndex;
  private GataLadronaMode gataLadronaMode;
}
