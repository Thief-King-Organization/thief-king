package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.rol.Player;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(
    name = "game_round_results",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_game_round_player_result",
            columnNames = {"game_id", "round_number", "player_id"}
        )
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameRoundResult {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "game_id", nullable = false)
  private Game game;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "player_id", nullable = false)
  private Player player;

  @Column(name = "round_number", nullable = false)
  private Integer roundNumber;

  @Column(nullable = false)
  private String alias;

  @Column(nullable = false)
  private Integer bet;

  @Column(nullable = false)
  private Integer wonTricks;

  @Column(nullable = false)
  private Integer roundBasePoints;

  @Column(nullable = false)
  private Integer trickBonusPoints;

  @Column(nullable = false)
  private Integer roundTotalPoints;

  @Column(nullable = false)
  private Integer accumulatedScore;

  @Column(nullable = false)
  private Boolean isWinner;

  @Column(name = "left_game", nullable = false)
  @Builder.Default
  private Boolean leftGame = false;
}
