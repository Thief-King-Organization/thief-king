package com.example.thief_king.service.game.bet;

import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import com.example.thief_king.model.entity.partida.Round;

@Component
public class BetValidator {

  public boolean areAllBetsDone(Round round, int numPlayers, Set<Integer> inactivePlayerIds) {
    return round.getBets() != null && round.getBets().size() == numPlayers - inactivePlayerIds.size();
  }

  public Integer getNextPlayerWithoutBet(Round round, int numPlayers, int fromIndex, Set<Integer> inactivePlayerIds) {
    for (int i = 1; i <= numPlayers; i++) {
      int next = (fromIndex + i) % numPlayers;
      if (!round.getBets().containsKey(next) && !inactivePlayerIds.contains(next)) {
        return next;
      }
    }
    return null;
  }

  public boolean isLastPlayerToBet(Round round, int numPlayers, Set<Integer> inactivePlayerIds) {
    int activeCount = numPlayers - inactivePlayerIds.size();
    return round.getBets() != null && round.getBets().size() == activeCount - 1;
  }

  public int getPreviousBetsTotal(Round round) {
    if (round.getBets() == null || round.getBets().isEmpty()) {
      return 0;
    }
    return round.getBets().values().stream().mapToInt(Integer::intValue).sum();
  }
}
