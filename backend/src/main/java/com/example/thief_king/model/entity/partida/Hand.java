package com.example.thief_king.model.entity.partida;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Hand {
  private Integer playerIndex;
  private List<Card> cards;
}
