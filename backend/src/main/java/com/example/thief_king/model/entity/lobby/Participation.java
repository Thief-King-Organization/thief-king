package com.example.thief_king.model.entity.lobby;

import com.example.thief_king.model.entity.rol.Player;
import com.example.thief_king.model.entity.partida.Game;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "participaciones")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Participation {

    @EmbeddedId
    private ParticipationId id;

    @ManyToOne
    @MapsId("jugadorId")
    @JoinColumn(name = "jugador_id")
    private Player player;

    @ManyToOne
    @MapsId("partidaId")
    @JoinColumn(name = "partida_id")
    private Game game;

    private Boolean isHost;
}