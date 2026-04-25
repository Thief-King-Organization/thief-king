package com.example.thief_king.model.entity.partida;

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
}
