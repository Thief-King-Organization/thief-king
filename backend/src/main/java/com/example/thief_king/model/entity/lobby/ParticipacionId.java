package com.example.thief_king.model.entity.lobby;

import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ParticipacionId implements Serializable {
    private Integer jugadorId;
    private Long partidaId;
}