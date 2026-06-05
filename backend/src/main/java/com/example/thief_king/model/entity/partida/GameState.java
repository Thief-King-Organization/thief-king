package com.example.thief_king.model.entity.partida;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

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

  @Builder.Default
  private Set<Integer> inactivePlayerIds = new HashSet<>();

  public int getActivePlayerCount() {
    return players.size() - inactivePlayerIds.size();
  }

  public int getNextActivePlayer(int fromIndex) {
    if (players.isEmpty()) return -1;
    int size = players.size();
    for (int i = 1; i <= size; i++) {
      int candidate = (fromIndex + i) % size;
      if (!inactivePlayerIds.contains(candidate)) return candidate;
    }
    return -1;
  }

  public int getNthActivePlayer(int n) {
    int found = 0;
    for (int i = 0; i < players.size(); i++) {
      if (!inactivePlayerIds.contains(i)) {
        if (found == n) return i;
        found++;
      }
    }
    return -1;
  }
}
