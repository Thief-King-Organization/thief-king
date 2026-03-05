package com.example.thief_king.model.entity.partida;

import com.example.thief_king.model.entity.lobby.Participacion;
import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.model.enums.EstadoPartida;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "partidas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Partida {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(unique = true, length = 10, nullable = true)
  private String codigo;

  @Column(nullable = false)
  private Boolean esPrivada;

  @Column(nullable = false)
  private Integer maxJugadores;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private EstadoPartida estado;

  @Column(nullable = false)
  private LocalDateTime fechaCreacion;

  private Integer rondaActual;
  private Integer turnoActual;

  @OneToOne
  @JoinColumn(name = "anfitrion_id")
  private Jugador anfitrion;

  @OneToMany(mappedBy = "partida", cascade = CascadeType.ALL, orphanRemoval = true)
  @Builder.Default
  private List<Participacion> participaciones = new ArrayList<>();
}