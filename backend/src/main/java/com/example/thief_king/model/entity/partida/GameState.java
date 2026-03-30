package com.example.thief_king.model.entity.partida;

import java.util.List;

import com.example.thief_king.model.entity.records.PlayerOnGame;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameState {
  private Long partidaId;
  private List<PlayerOnGame> players;
  private Mazo mazo;
  private Round currentRound;
  private Integer numeroRonda;
}
