package com.example.thief_king.model.entity.partida;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Card {
  private Integer id;

  private CardType cardType;
}
