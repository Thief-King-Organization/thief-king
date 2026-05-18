package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.rol.Player;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "game_results", indexes = {
    @Index(name = "idx_player_fecha", columnList = "player_id, fecha_fin")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GameResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id", nullable = false)
    private Game game;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "player_id", nullable = false)
    private Player player;

    @Column(nullable = false)
    private Integer finalScore;

    @Column(nullable = false)
    private Integer ranking;

    @Column(nullable = false)
    private LocalDateTime endDate;
}
