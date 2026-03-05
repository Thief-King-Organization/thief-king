package com.example.thief_king.model.entity.partida;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Carta {
  private Integer id;

  private TipoCarta tipoCarta;
}
