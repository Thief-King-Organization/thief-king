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
  private Long gameId;
  private List<PlayerOnGame> players;
  private Deck deck;
  private Round currentRound;
  private Integer roundNumber;
  List<CardType> cardTypes;
}
