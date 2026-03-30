package com.example.thief_king.model.entity.partida;

import java.util.List;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Trick {
  private Integer turn;
  private Integer leader;
  private Boolean isClosed;

  private List<Play> plays;
}
