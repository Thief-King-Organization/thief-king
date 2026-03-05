package com.example.thief_king.model.entity.lobby;

import com.example.thief_king.model.entity.rol.Jugador;
import com.example.thief_king.model.entity.partida.Partida;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "participaciones")
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Participacion {

    @EmbeddedId
    private ParticipacionId id;

    @ManyToOne
    @MapsId("jugadorId")
    @JoinColumn(name = "jugador_id")
    private Jugador jugador;

    @ManyToOne
    @MapsId("partidaId")
    @JoinColumn(name = "partida_id")
    private Partida partida;

    private Boolean esAnfitrion;
}