package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.lobby.Participation;
import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.enums.GameStateEnum;
import com.example.thief_king.model.enums.ScoringMethod;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "games")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Game {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true, length = 10, nullable = true)
  private String code;

  @Column(nullable = false)
  private Boolean isPrivate;

  @Column(nullable = false)
  private Integer maxPlayers;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private GameStateEnum state;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  @Builder.Default
  private ScoringMethod scoringMethod = ScoringMethod.CLASSIC;

  @Column(nullable = false)
  private LocalDateTime creationDate;

  private Integer currentRound;
  private Integer currentTurn;

  @OneToOne
  @JoinColumn(name = "host_id")
  private Player host;

  @OneToMany(mappedBy = "game", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private List<Participation> participations = new ArrayList<>();
}